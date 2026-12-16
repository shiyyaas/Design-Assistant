// Run from the repository root. Only execute the exact archived source below.
const { createCanvas } = require('@napi-rs/canvas');
const assert = require('node:assert/strict');
const src = require('node:child_process').execFileSync('git', [
  'show', '4ce11522c9ab38a2bf0d90632d88ebb1bbbdecb9:backend/web/mirror.js'
], {encoding:'utf8'});
assert.equal(require('node:crypto').createHash('sha256').update(src).digest('hex'),
  '9b23c4713402078bd5ff29163cf41465cf734d3adb9620d3750b0a01c02aad92');
const lines = (a,b) => src.split('\n').slice(a-1,b).join('\n');
const canvas = () => createCanvas(480,640);
const fill = (g,color) => { g.fillStyle=color; g.fillRect(0,0,480,640); };
const video=canvas();
fill(video.getContext('2d'),'blue');
const data=Uint8Array.from({length:480*640}, (_,i)=>Math.floor((i%480)/80));
const mask={width:480,height:640,getAsUint8Array:()=>data};
for(const clipped of [true,false]){
  for(const corrected of [false,true]){
    const layers={frame:canvas(),restore:canvas(),warped:canvas(),clothes:canvas()};
    const ctx=canvas().getContext('2d');
    // Replace only the mesh rasterisation with a solid red patch.
    const header=lines(4,12)+'\nconst smoothed=[]; function drawWarp(){'+
      'const warped=layers.warped.getContext("2d");fill(warped,"red");'+
      (clipped ? lines(203,205) : '')+'}';
    const composite=corrected ?
      [lines(241,254),"restore.globalCompositeOperation='source-in';",
       lines(256,256),lines(259,268)].join('\n') : lines(241,268);
    const run=new Function('layers','ctx','video','mask','fill',
      [header, lines(208,239), composite, 'return composite(mask)'].join('\n'));
    assert(run(layers,ctx,video,mask,fill));
    const colors=Array.from({length:6},(_,i)=>{
      const [r,g,b,a]=ctx.getImageData(80*i+40,320,1,1).data;
      return a===255 && g===0 && r+b===255 ? (r===255?'R':'B') : '?';
    }).join('');
    console.log({clipped,corrected,colors});
    assert.equal(colors,clipped ? (corrected?'BBBBRB':'BBBBBB') :
      (corrected?'RBBBRR':'RRRRBR'));
  }
}
