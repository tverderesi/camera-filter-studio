#!/usr/bin/env python3
"""Stage private Lightroom preset recipes and optionally export with the desktop app."""
import argparse
import json
from pathlib import Path
import re
import subprocess

MAX_BYTES = 256 * 1024
MAX_FILES = 2000
NUMBER = r"[-+]?(?:\d+(?:\.\d*)?|\.\d+)(?:[Ee][-+]?\d+)?"
SCALAR = re.compile(rf'(?m)^\s*([A-Za-z][A-Za-z0-9]*)\s*=\s*("(?:[^"\\\r\n]|\\["\\])*"|{NUMBER}|true|false)\s*,?\s*$')
CURVE = re.compile(r"(?m)^\s*(ToneCurve(?:PV2012(?:Red|Green|Blue)?)?)\s*=\s*\{([\s\d,]+)\}")
SETTINGS = re.compile(r"(?m)^\s*settings\s*=\s*\{\s*$")
KEY = re.compile(r"(?m)^\s*([A-Za-z][A-Za-z0-9]*)\s*=")
BANDS = ("Red", "Orange", "Yellow", "Green", "Aqua", "Blue", "Purple", "Magenta")


def read_preset(source):
    with source.open("rb") as stream:
        data = stream.read(MAX_BYTES + 1)
    if len(data) > MAX_BYTES:
        raise ValueError("Preset exceeds 256 KiB")
    text = data.decode("utf-8-sig")
    starts = list(SETTINGS.finditer(text))
    if len(starts) != 1:
        raise ValueError("Expected one Lightroom settings table")
    # Supported values are on their own lines; no Lua or external asset is executed.
    tail = text[starts[0].end():]
    depth, quoted, escaped = 1, False, False
    direct = []
    for line in tail.splitlines():
        if depth == 1 or (depth == 2 and re.fullmatch(r"[\s\d,]*\}?,?", line)):
            direct.append(line)
        for character in line:
            if quoted:
                if escaped:
                    escaped = False
                elif character == chr(92):
                    escaped = True
                elif character == '"':
                    quoted = False
            elif character == '"':
                quoted = True
            elif character == "{":
                depth += 1
            elif character == "}":
                depth -= 1
                if depth == 0:
                    break
        if depth == 0:
            break
        if quoted:
            raise ValueError("Unterminated quoted Lightroom value")
        # Curve coordinates may span multiple lines. Keep only pure numeric
        # lines from nested tables; never treat their keys as top-level edits.
    if depth != 0:
        raise ValueError("Unterminated Lightroom settings table")
    settings = "\n".join(direct)
    settings_values = {}
    for key, val in SCALAR.findall(settings):
        if key in settings_values:
            raise ValueError(f"Duplicate setting: {key}")
        settings_values[key] = val
    return settings, settings_values


def to_recipe(settings, values):
    consumed = set()
    retained = {}
    unsupported = set()

    def number(keys, default, low, high):
        for key in keys:
            if key in values:
                consumed.add(key)
                if not re.fullmatch(NUMBER, values[key]):
                    raise ValueError(f"Invalid numeric setting: {key}")
                value = float(values[key])
                if not low <= value <= high:
                    raise ValueError(f"{key} is outside the supported source range")
                return value
        return default

    exposure = number(("Exposure2012", "Exposure"), None, -5, 5)
    brightness = number(("Brightness",), 0, -150, 150) / 150 if exposure is None else exposure / 5
    contrast = number(("Contrast2012", "Contrast"), 0, -100, 100)
    saturation = number(("Saturation",), 0, -100, 100)
    for canonical, legacy in (("Exposure2012", "Exposure"), ("Contrast2012", "Contrast")):
        if canonical in consumed and legacy in values:
            consumed.add(legacy)
    base = {"brightness": brightness, "contrast": 1 + contrast / 100,
            "saturation": 1 + saturation / 100, "hue": 0,
            "gamma-r": 1, "gamma-g": 1, "gamma-b": 1}

    for band in BANDS:
        keys = [f"{channel}Adjustment{band}" for channel in ("Hue", "Saturation", "Luminance")]
        if any(key in values for key in keys):
            retained[f"hsl.{band.lower()}"] = ",".join(
                str(int(number((key,), 0, -100, 100))) for key in keys)
            unsupported.add("selective-color")

    curves = {}
    for key, array in CURVE.findall(settings):
        if key in curves:
            raise ValueError(f"Duplicate curve: {key}")
        pts = [int(p.strip()) for p in array.split(",") if p.strip()]
        if not (4 <= len(pts) <= 128 and len(pts) % 2 == 0
                and all(0 <= n <= 255 for n in pts)
                and all(a < b for a, b in zip(pts[::2], pts[2::2]))):
            raise ValueError(f"Invalid Lightroom curve: {key}")
        curves[key] = "; ".join(f"{x*257},{y*257}" for x, y in zip(pts[::2], pts[1::2]))
        consumed.add(key)
    for channel, key in (("master", "ToneCurvePV2012"), ("red", "ToneCurvePV2012Red"),
                         ("green", "ToneCurvePV2012Green"), ("blue", "ToneCurvePV2012Blue")):
        curve = curves.get(key, curves.get("ToneCurve") if channel == "master" else None)
        if curve:
            retained[f"curve.{channel}"] = curve
            unsupported.add("tone-curve")

    for name, keys, ranges, omission in (
        ("grain", ("GrainAmount", "GrainSize", "GrainFrequency"),
         [(0, 100)] * 3, "grain"),
        ("split-tone", ("SplitToningShadowHue", "SplitToningShadowSaturation",
                        "SplitToningHighlightHue", "SplitToningHighlightSaturation", "SplitToningBalance"),
         [(0, 360), (0, 100), (0, 360), (0, 100), (-100, 100)], "selective-color"),
    ):
        if any(key in values for key in keys):
            retained[name] = ",".join(str(int(number((key,), 0, *bounds))) for key, bounds in zip(keys, ranges))
            unsupported.add(omission)

    # Keep private names in the source files; no manufacturer labels are injected into the app.
    classifications = {
        "CameraProfile": "camera-profile", "CameraProfileDigest": "camera-profile",
        "Look": "color-lookup", "LookTable": "color-lookup", "CorrectionMasks": "local-masks",
        "Temperature": "white-balance", "Tint": "white-balance", "WhiteBalance": "white-balance",
    }
    keys = set(KEY.findall(settings))
    for key, omission in classifications.items():
        if key in keys:
            consumed.add(key)
            unsupported.add(omission)

    unhandled = sorted(keys - consumed - {"ProcessVersion", "Version"})
    if unhandled:
        unsupported.add("other")
    mapped = brightness != 0 or contrast != 0 or saturation != 0
    for key, target in (("CameraProfile", "source.profile"), ("ProcessVersion", "source.process")):
        if key in values:
            raw = values[key]
            label = raw.strip('"').strip()
            if 1 <= len(label) <= 128 and all(ord(c) >= 32 and not 127 <= ord(c) <= 159 for c in label):
                retained[target] = label
    if not mapped and not any(not field.startswith("source.") for field in retained):
        raise ValueError("No supported adjustments; no neutral substitute was generated")
    if not mapped:
        native = "retained recipe only; native effect would be neutral"
    else:
        native = "approximation; Lightroom's rendering and profiles are not exported"

    lines = ["camera-recipe/v1", *(f"{k} = {v:.12f}" for k, v in base.items())]
    lines += [f"{k} = {v}" for k, v in sorted(retained.items())]
    if unsupported:
        lines.append("unsupported = " + ",".join(sorted(unsupported)))
    return "\n".join(lines) + "\n", native, unhandled, mapped


def run_batch(source, destination, compiler=None):
    source = source.resolve(strict=True)
    destination = destination.resolve()
    if not source.is_dir() or destination.is_relative_to(source):
        raise ValueError("Use a source directory and a new output directory outside it")
    candidates = []
    for path in source.rglob("*"):
        if path.is_file() and not path.is_symlink():
            candidates.append(path)
            if len(candidates) > MAX_FILES:
                raise ValueError("Too many files; split into batches of at most 2,000")
    destination.mkdir()
    results = []
    for index, entry in enumerate(sorted(candidates), start=1):
        row = {"source": entry.relative_to(source).as_posix()}
        results.append(row)
        if entry.suffix.lower() != ".lrtemplate":
            row.update(status="skipped", detail="Not a Lightroom .lrtemplate source")
            continue
        try:
            recipe, detail, unhandled, native = to_recipe(*read_preset(entry))
            # Numeric directories avoid source-name collisions on case-insensitive
            # filesystems. The manifest preserves the original path and ++/--.
            folder = destination / f"{index:04d}"
            folder.mkdir()
            output = folder / "look.recipe"
            output.write_text(recipe, encoding="utf-8")
            row.update(status="recipe", path=output.relative_to(destination).as_posix(),
                       detail=detail, unhandled=unhandled)
            if compiler is not None and native:
                result = subprocess.run(
                    [str(compiler), "--compile-camera-recipe", str(output), str(folder / "profiles")],
                    capture_output=True, text=True, timeout=45, check=False)
                if result.returncode != 0 or set(p.name for p in (folder / "profiles").glob("*")) != {"camera.pro", "camera.air"}:
                    row.update(status="failed", detail="Camera compile failed; inspect this item's output")
                else:
                    row.update(status="compiled", warnings=result.stderr.splitlines())
        except (OSError, ValueError, subprocess.TimeoutExpired) as error:
            row.update(status="failed", detail=str(error))
    (destination / "manifest.json").write_text(json.dumps(results, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")
    return results


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("source", type=Path)
    parser.add_argument("new_output", type=Path)
    parser.add_argument("--compiler", type=Path, help="Path to the desktop Camera Filter Studio executable")
    args = parser.parse_args()
    try:
        compiler = args.compiler.resolve(strict=True) if args.compiler else None
        results = run_batch(args.source, args.new_output, compiler)
    except (OSError, ValueError) as error:
        parser.exit(2, f"{error}\n")
    print(f"Recorded {len(results)} inputs in manifest.json")
    return 1 if any(row["status"] == "failed" for row in results) else 0


if __name__ == "__main__":
    raise SystemExit(main())
