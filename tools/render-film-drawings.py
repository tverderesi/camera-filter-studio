#!/usr/bin/env python3
"""Regenerate the original 2D cartridge artwork (requires Inkscape)."""
from pathlib import Path
import os
import subprocess
import tempfile

OUTPUT = Path(__file__).resolve().parents[1] / 'composeApp/src/commonMain/composeResources/drawable'

# Original label designs. Stock references inform color only; no package graphics or type are reproduced.
PALETTES = {
    'original': ('#d4cab8', '#849086', '#d6e4cf', '#31423c', 'split'),
    'bright': ('#ecddab', '#aeba8f', '#f4aa60', '#253c2d', 'sun'),
    'warm': ('#edb952', '#de7853', '#fff1ba', '#382827', 'sun'),
    'cool': ('#8aadc3', '#62688c', '#bfdfd0', '#24324c', 'split'),
    'vivid': ('#6ab77b', '#4475a0', '#e4ce7d', '#163c36', 'prism'),
    'mono': ('#e3dbc9', '#8a878c', '#f1ead8', '#353442', 'prism'),
    'hard': ('#dbbc55', '#ebe2c7', '#b48a41', '#343340', 'split'),
}

def svg(paper, band, ink, dark, motif):
    signature = {
        'sun': f'<circle cx="73" cy="92" r="21" fill="{ink}"/><path d="M52 93h42m-39 8h36m-31 8h26" stroke="{dark}" stroke-width="3" opacity=".34"/>',
        'split': f'<path d="M48 109 82 66l20 47H48Z" fill="{ink}"/><path d="m57 113 30-35 15 35Z" fill="{dark}" opacity=".7"/>',
        'prism': f'<path d="m72 65 29 27-29 27-29-27Z" fill="{ink}"/><path d="m72 74 20 18-20 19-20-19Z" fill="{dark}" opacity=".6"/>',
    }[motif]
    holes = ''.join(f'<rect x="{x}" y="{y}" width="6" height="6" rx="1.5" fill="#25212c"/>' for x in (120, 132, 144) for y in (58, 96))
    return f'''<svg xmlns="http://www.w3.org/2000/svg" width="180" height="196" viewBox="0 0 180 196">
  <defs>
    <linearGradient id="tint"><stop stop-color="#1b1722" stop-opacity=".42"/><stop offset=".44" stop-color="#fff" stop-opacity=".18"/><stop offset="1" stop-color="#15121c" stop-opacity=".36"/></linearGradient>
    <linearGradient id="metal"><stop stop-color="#261f2a"/><stop offset=".43" stop-color="#514a57"/><stop offset="1" stop-color="#201b25"/></linearGradient>
    <linearGradient id="leader"><stop stop-color="#664031"/><stop offset="1" stop-color="#aa714a"/></linearGradient>
    <clipPath id="body"><path d="M33 41h78v116q-37 14-78 0Z"/></clipPath>
  </defs>
  <ellipse cx="80" cy="175" rx="55" ry="6" fill="#151220" opacity=".35"/>
  <path d="M103 60c16-11 37-15 60-7l-3 58c-25 1-42 8-56 16Z" fill="url(#leader)" stroke="#55392f" stroke-width="2"/>
  <path d="M142 109q16-3 18-7l-1 9q-9 0-17 2Z" fill="#d29457" opacity=".55"/>
  {holes}
  <path d="M58 34V21q15-8 29 0v13Z" fill="url(#metal)"/>
  <ellipse cx="72.5" cy="20" rx="14.5" ry="4" fill="#514856"/>
  <ellipse cx="72.5" cy="20" rx="8" ry="2" fill="#211d27"/>
  <path d="M31 44h82v114q-39 16-82 0Z" fill="#211c27" stroke="#201923" stroke-width="2"/>
  <g clip-path="url(#body)">
    <rect x="33" y="42" width="79" height="120" fill="{paper}"/>
    <path d="M29 127q47 8 86-4v34q-43 13-86 0Z" fill="{band}"/>
    <path d="M32 53q44 9 80 0" stroke="#fff" stroke-opacity=".27" stroke-width="2" fill="none"/>
    {signature}
    <path d="M49 140h46m-46 6h28" stroke="{dark}" stroke-width="2.6" stroke-linecap="round" opacity=".6"/>
    <rect x="33" y="42" width="79" height="123" fill="url(#tint)"/>
  </g>
  <path d="M30 43q43-15 84 0v8q-40 12-84 0Z" fill="url(#metal)" stroke="#27202c" stroke-width="2"/>
  <path d="M34 44q39-9 76 0" stroke="#8b8195" stroke-opacity=".66" stroke-width="2" fill="none" stroke-linecap="round"/>
  <path d="M30 151q43 13 84 0v9q-40 14-84 0Z" fill="url(#metal)" stroke="#27202c" stroke-width="2"/>
  <path d="M36 158q39 9 71 0" stroke="#8b8195" stroke-opacity=".60" stroke-width="2" fill="none" stroke-linecap="round"/>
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
