// Render a MusicXML file to one tall SVG page with Verovio.
// Usage: node render.mjs IN.musicxml OUT.svg PAGE_WIDTH
import createVerovioModule from 'verovio/wasm';
import { VerovioToolkit } from 'verovio/esm';
import fs from 'fs';
const [,, input, out, width] = process.argv;
const VerovioModule = await createVerovioModule();
const tk = new VerovioToolkit(VerovioModule);
tk.setOptions({ pageWidth: Number(width), pageHeight: 60000, scale: 50, adjustPageHeight: true, header: 'none', footer: 'none', pageMarginLeft: 50, pageMarginRight: 50, pageMarginTop: 0, pageMarginBottom: 0, spacingSystem: 14, breaks: 'auto', svgViewBox: true, svgRemoveXlink: true, systemMaxPerPage: 24 });
tk.loadData(fs.readFileSync(input, 'utf8'));
fs.writeFileSync(out, tk.renderToSVG(1));
