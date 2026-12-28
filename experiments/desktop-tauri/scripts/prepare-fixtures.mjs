// Copy existing repository-owned debug photos; never read the real user wardrobe.
import {copyFile,mkdir,access} from 'node:fs/promises';
import {resolve} from 'node:path';
import {fileURLToPath} from 'node:url';
const root=fileURLToPath(new URL('../', import.meta.url));
const source=resolve(root,'../../apps/android/app/src/debug/res/drawable-nodpi');
const target=resolve(root,'public/garments');
await mkdir(target,{recursive:true});
for(const name of ['blazer','dress','ivory','jeans','loafers','sage','sweater','tee','trousers']){
  const dst=resolve(target,name+'.webp');
  try { await copyFile(resolve(source,name+'.webp'),dst); }
  catch(e){ await access(dst).catch(()=>{throw new Error('Missing repository fixture '+name,{cause:e})}); }
}
