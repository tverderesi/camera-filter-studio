import importlib.util
import json
import os
from pathlib import Path
import sys
import tempfile
import unittest
from unittest.mock import patch

spec = importlib.util.spec_from_file_location("batch", Path(__file__).with_name("import-lightroom-recipes.py"))
batch = importlib.util.module_from_spec(spec)
spec.loader.exec_module(batch)


def preset(settings):
    return 's = {\nvalue = {\nsettings = {\n' + settings + '\n},\n},\n}'


class ImportTest(unittest.TestCase):
    def setUp(self):
        workspace = tempfile.TemporaryDirectory()
        self.addCleanup(workspace.cleanup)
        self.root = Path(workspace.name)
        self.source = self.root / "source"
        self.source.mkdir()
        self.output = self.root / "output"

    def add(self, name, contents):
        path = self.source / name
        path.parent.mkdir(parents=True, exist_ok=True)
        path.write_text(contents, encoding="utf-8")

    def test_preserves_variants_and_invokes_camera_compiler(self):
        self.add("A/Example++.lrtemplate", preset('Exposure2012 = 0.5,\nSaturation = 20,\nToneCurvePV2012 = {\n  0, 5,\n  255, 250,\n},\nCameraProfile = "Demo",'))
        self.add("B/Example--.lrtemplate", preset("Exposure2012 = -0.5,"))
        self.add("B/Example.cube", "LUT_3D_SIZE 2")
        seen = []

        def compile_recipe(args, **options):
            self.assertFalse(options.get("shell", False))
            self.assertEqual(args[1], "--compile-camera-recipe")
            seen.append(Path(args[2]).read_text())
            path = Path(args[3])
            path.mkdir()
            for filename in ("camera.pro", "camera.air"):
                (path / filename).write_text("native fixture")
            return batch.subprocess.CompletedProcess(args, 0, "", "fixture warning\n")

        with patch.object(batch.subprocess, "run", compile_recipe):
            results = batch.run_batch(self.source, self.output, Path(sys.executable))
        self.assertEqual([row["status"] for row in results], ["compiled", "compiled", "skipped"])
        self.assertEqual([row["source"] for row in results], ["A/Example++.lrtemplate", "B/Example--.lrtemplate", "B/Example.cube"])
        self.assertIn("brightness = 0.100000000000", seen[0])
        self.assertIn("brightness = -0.100000000000", seen[1])
        self.assertIn("curve.master = 0,1285; 65535,64250", seen[0])
        self.assertIn("source.profile = Demo", seen[0])
        self.assertEqual(json.loads((self.output / "manifest.json").read_text()), results)

    def test_keeps_rich_edits_without_emitting_fake_neutral_camera_files(self):
        self.add("rich.lrtemplate", preset("Saturation = 0,\nHueAdjustmentRed = 15,\nCorrectionMasks = {\nSaturation = 90,\n},"))
        with patch.object(batch.subprocess, "run", side_effect=AssertionError("not a native adjustment")):
            row, = batch.run_batch(self.source, self.output, Path(sys.executable))
        self.assertEqual(row["status"], "recipe")
        self.assertIn("native effect would be neutral", row["detail"])
        value = (self.output / row["path"]).read_text()
        self.assertIn("saturation = 1.000000000000", value)
        self.assertIn("hsl.red = 15,0,0", value)
        self.assertIn("local-masks", value)

    @unittest.skipUnless(os.environ.get("CAMERA_RECIPE_COMPILER"), "requires packaged desktop launcher")
    def test_compiles_both_formats_with_packaged_studio(self):
        self.add("Example++.lrtemplate", preset("Exposure2012 = 0.5,\nContrast2012 = 12,"))
        self.add("Example--.lrtemplate", preset("Exposure2012 = -0.5,\nContrast2012 = -12,"))
        launcher = Path(os.environ["CAMERA_RECIPE_COMPILER"]).resolve(strict=True)
        rows = batch.run_batch(self.source, self.output, launcher)
        self.assertEqual([r["status"] for r in rows], ["compiled", "compiled"])
        for suffix in ("pro", "air"):
            first = (self.output / "0001" / "profiles" / f"camera.{suffix}").read_bytes()
            second = (self.output / "0002" / "profiles" / f"camera.{suffix}").read_bytes()
            self.assertTrue(first and second)
            self.assertNotEqual(first, second)

    def test_does_not_follow_links_or_overwrite_and_reports_bad_input(self):
        self.add("bad.lrtemplate", preset('Saturation = "100",'))
        self.add("good.lrtemplate", preset("Contrast2012 = 10,"))
        (self.source / "linked.lrtemplate").symlink_to(self.source / "good.lrtemplate")
        rows = batch.run_batch(self.source, self.output)
        self.assertEqual([row["status"] for row in rows], ["failed", "recipe"])
        self.assertIn("Invalid numeric setting", rows[0]["detail"])
        self.assertTrue((self.source / "good.lrtemplate").is_file())
        with self.assertRaises(FileExistsError):
            batch.run_batch(self.source, self.output)
        with self.assertRaises(ValueError):
            batch.run_batch(self.source, self.source / "embedded")


if __name__ == "__main__":
    unittest.main()
