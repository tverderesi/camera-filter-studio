#!/usr/bin/env python3
"""Regenerate the original 2D cartridge artwork (requires Inkscape)."""
from pathlib import Path
import os
import subprocess
import tempfile

OUTPUT = Path(__file__).resolve().parents[1] / 'composeApp/src/commonMain/composeResources/drawable'

# One flat hue and one accent strip per look. No brand labels or gradients.
PALETTES = {
    'original': ('#E1E0D7', '#A6A59B'),
    'bright': ('#F9EDAD', '#DCB849'),
    'warm': ('#F9C97A', '#D87946'),
    'cool': ('#BBDEED', '#6793B6'),
    'vivid': ('#AEE0A7', '#55976C'),
    'mono': ('#E0DCE0', '#A099A4'),
    'hard': ('#D3C2EA', '#8D74B1'),
}

def svg(paper, band):
    holes = ''.join(
        f'<rect x="{x}" y="{y}" width="4.7" height="5.4" rx="1.4"/>'
        for y, positions in ((58, (112, 123, 134, 145, 156)), (127, (110, 120, 128)))
        for x in positions
    )
    return f'''<svg xmlns="http://www.w3.org/2000/svg" width="180" height="196" viewBox="0 0 180 196">
  <path fill="#100D17" fill-opacity=".52" d="M46 146h64l22 20H64l-25-10Z"/>
  <g stroke="#211D29" stroke-width="4.4" stroke-linejoin="round">
    <path fill="#E1B282" d="M100 50h67v27c-19 2-28 22-31 60h-36Z"/>
    <rect x="39" y="34" width="63" height="116" rx="3" fill="{paper}"/>
    <path d="M43 119h55v22H43z" fill="{band}" stroke="none"/>
    <rect x="60" y="21" width="21" height="15" rx="2" fill="#B6ADB9"/>
    <rect x="31" y="35" width="79" height="15" rx="4" fill="#EFE9E3"/>
    <rect x="31" y="137" width="79" height="15" rx="4" fill="#EFE9E3"/>
  </g>
  <g fill="#211D29">{holes}</g>
</svg>'''


if __name__ == '__main__':
    OUTPUT.mkdir(parents=True, exist_ok=True)
    with tempfile.TemporaryDirectory() as work:
        tmp = Path(work)
        env = dict(os.environ, XDG_CONFIG_HOME=str(tmp), XDG_CACHE_HOME=str(tmp))
        for name, colors in PALETTES.items():
            source = tmp / f'{name}.svg'
            source.write_text(svg(*colors), encoding='utf-8')
            subprocess.run(
                ['inkscape', str(source), '--export-width=270', f'--export-filename={OUTPUT / f"roll_{name}.png"}'],
                env=env, check=True,
            )
