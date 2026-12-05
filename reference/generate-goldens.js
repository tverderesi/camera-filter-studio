#!/usr/bin/env node
// Executes the preserved generators without changing them. Run from repository root.
const fs = require('fs');
const vm = require('vm');
const path = require('path');
const context = { window: {}, console, Math, Array, Uint8Array };
vm.createContext(context);
for (const file of ['V105_filters.js', 'D72Kamera.js']) {
  vm.runInContext(fs.readFileSync(path.join(__dirname, file), 'utf8'), context, { filename: file });
}

function pro(p) {
  const matrix = [[0,0,0],[0,0,0],[0,0,0]];
  context.window.V105Filters.makeCCMatrix(p.saturation, p.hue, matrix);
  const ints = matrix.flat().map(v => Math.round(v * 1024));
  const table = Array.from({length: 256}, () => [0,0,0]);
  context.window.V105Filters.makeSegDLookupTable(p.brightness,p.contrast,p.gammaR,p.gammaG,p.gammaB,table);
  return `${p.brightness}, ${p.contrast.toFixed(2)}, ${p.saturation.toFixed(2)}, ${p.hue}, ${p.gammaR.toFixed(2)}, ${p.gammaG.toFixed(2)}, ${p.gammaB.toFixed(2)}\n` +
    `${ints[0]}, ${ints[1]}, ${ints[2]}, \n${ints[3]}, ${ints[4]}, ${ints[5]}, \n${ints[6]}, ${ints[7]}, ${ints[8]}\n` +
    [0,1,2].map(c => table.map(x => Math.round(x[c])).join(', ')).join('\n') + '\n';
}
const defaults = {brightness:0,contrast:1,saturation:1,hue:0,gammaR:1,gammaG:1,gammaB:1};
const airDefaults = {...defaults,brightness:128,contrast:128};
const cases = {
  'pro-default.pro': pro(defaults),
  'pro-combined.pro': pro({brightness:-20,contrast:1.3,saturation:.85,hue:15,gammaR:1.2,gammaG:1.1,gammaB:.9}),
  'air-default.air': context.window.D72KameraFilters.generateD72ParameterFile(airDefaults),
  'air-combined.air': context.window.D72KameraFilters.generateD72ParameterFile({brightness:110,contrast:140,saturation:.85,hue:-15,gammaR:1.2,gammaG:1.1,gammaB:.9})
};
const dir = path.join(__dirname, 'goldens'); fs.mkdirSync(dir, {recursive:true});
for (const [name, body] of Object.entries(cases)) fs.writeFileSync(path.join(dir,name), body);
console.log(`Generated ${Object.keys(cases).length} fixtures from preserved JavaScript.`);
