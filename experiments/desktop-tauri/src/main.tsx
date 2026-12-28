import React,{useState,useEffect,useRef,lazy,Suspense} from 'react';
import {createRoot} from 'react-dom/client';
import {MotionConfig,motion} from 'motion/react';
import {Shirt,Camera,Footprints,Settings,Search,Plus,RefreshCw,ArrowLeft,Maximize2,Minus,X,Box,Sun,Moon,Film,Activity} from 'lucide-react';
import {isTauri} from '@tauri-apps/api/core';
import {getCurrentWindow} from '@tauri-apps/api/window';
import './style.css';
const Viewer=lazy(()=>import('./viewer'));
const garments=[{id:'ivory',name:'Ivory shirt',category:'Tops'},{id:'blazer',name:'Black blazer',category:'Outerwear'},{id:'trousers',name:'Tailored trousers',category:'Bottoms'},{id:'tee',name:'White tee',category:'Tops'},{id:'sweater',name:'Tan sweater',category:'Tops'},{id:'loafers',name:'Loafers',category:'Shoes'},{id:'jeans',name:'Dark jeans',category:'Bottoms'},{id:'sage',name:'Sage top',category:'Tops'},{id:'dress',name:'Black dress',category:'Dresses'}];
type Garment=typeof garments[number];
type Route='wardrobe'|'detail'|'review'|'camera'|'viewer'|'settings';
const photo=(g:Garment)=>'/garments/'+g.id+'.webp';
function RuntimeCamera(){
 const video=useRef<HTMLVideoElement>(null), stream=useRef<MediaStream|null>(null), request=useRef(0);
 const [status,setStatus]=useState('Camera not requested'),[devices,setDevices]=useState<MediaDeviceInfo[]>([]),[selected,setSelected]=useState(''),[active,setActive]=useState(false);
 function release(){request.current++;stream.current?.getTracks().forEach(t=>t.stop());stream.current=null;if(video.current)video.current.srcObject=null;}
 function stop(){release();setActive(false);setStatus('Camera stopped');}
 useEffect(()=>{const hide=()=>{if(document.hidden)stop()};document.addEventListener('visibilitychange',hide);return()=>{document.removeEventListener('visibilitychange',hide);release()}},[]);
 async function start(){
   release();const id=request.current;setStatus('Requesting camera access');setActive(false);
   try{
    if(!navigator.mediaDevices?.getUserMedia)throw Error('Camera API unavailable in this context');
    const media=await navigator.mediaDevices.getUserMedia({audio:false,video:{width:{ideal:640},height:{ideal:480},...(selected?{deviceId:{exact:selected}}:{})}});
    if(id!==request.current){media.getTracks().forEach(t=>t.stop());return}
    stream.current=media;if(video.current)video.current.srcObject=media;
    setActive(true);const track=media.getVideoTracks()[0];const settings=track.getSettings();setStatus('Active • '+settings.width+' × '+settings.height+' • '+(settings.frameRate??'unknown')+' fps requested/negotiated; not measured');
    track.addEventListener('ended',()=>{if(id===request.current)stop()},{once:true});
    const found=await navigator.mediaDevices.enumerateDevices();if(id===request.current)setDevices(found.filter(d=>d.kind==='videoinput'));
   }catch(e){if(id===request.current){release();setActive(false);setStatus('Unavailable: '+(e instanceof Error?e.message:String(e)))}}
 }
 return <section className="stack"><div className="panel"><span className="eyebrow">CAMERA CAPABILITY PROBE</span><p>No recording, uploads or AI tracking. Access is requested only by Start.</p><label>Webcam<select value={selected} onChange={e=>setSelected(e.target.value)}><option value="">Default camera</option>{devices.map((d,i)=><option value={d.deviceId} key={d.deviceId}>{d.label||'Camera '+(i+1)}</option>)}</select></label><div className="actions"><button className="primary" onClick={start}>Start camera</button><button onClick={stop}>Stop camera</button></div><p role="status">{status}</p></div><div className="video"><video ref={video} muted autoPlay playsInline/>{!active&&<span>Camera is off</span>}</div><small>Secure context: {String(window.isSecureContext)} · Browser camera API: {String(Boolean(navigator.mediaDevices?.getUserMedia))}</small></section>
}
function Review(){
 const video=useRef<HTMLVideoElement>(null);const [time,setTime]=useState(0),[dur,setDur]=useState(6);
 return <div className="detail-grid"><div className="stack"><div className="panel padless"><video controls preload="metadata" ref={video} src="/fixtures/seek-test.mp4" onLoadedMetadata={()=>setDur(video.current?.duration||6)} onTimeUpdate={()=>setTime(video.current?.currentTime||0)}/></div><div className="panel"><label>Timeline <span data-testid="time">{time.toFixed(2)} s</span><input aria-label="Seek video" type="range" min={0} max={dur} step={.1} value={time} onChange={e=>{if(video.current){video.current.currentTime=Number(e.target.value);setTime(Number(e.target.value))}}}/></label><div className="actions"><button onClick={()=>{if(video.current)video.current.currentTime=1}}>1 s</button><button onClick={()=>{if(video.current)video.current.currentTime=4}}>4 s</button><button onClick={()=>{if(video.current)video.current.playbackRate=video.current.playbackRate===1?.75:1}}>0.75× / 1×</button></div></div></div><aside className="panel"><span className="eyebrow">SYNTHETIC CLIP</span><h2>Playback and seeking</h2><p>This six-second test pattern is not a runway video. No AI analysis has been produced.</p><p>Inspect native WebView playback, timestamps and fallback in the packaged shell.</p></aside></div>
}
function App(){
 const [route,setRoute]=useState<Route>('wardrobe'),[theme,setTheme]=useState('light'),[query,setQuery]=useState(''),[category,setCategory]=useState('All'),[item,setItem]=useState<Garment>(garments[0]);const [note,setNote]=useState('');
 useEffect(()=>{document.documentElement.dataset.theme=theme},[theme]);
 function nav(r:Route){setRoute(r);setNote('')}
 const title=route==='wardrobe'?'Wardrobe':route==='detail'?'Garment detail':route==='review'?'Runway review':route==='camera'?'Mirror':route==='viewer'?'3D garment viewer':'Settings';
 const active=route==='detail'||route==='viewer'?'wardrobe':route;
 async function nativeWindow(action:'minimize'|'toggleMaximize'|'close'){try{if(!isTauri())return;await getCurrentWindow()[action]()}catch(e){setNote(String(e))}}
 return <MotionConfig reducedMotion="user"><div className="shell"><header className="titlebar" data-tauri-drag-region><div data-tauri-drag-region>Fashyy Research <span className="pill">Isolated spike</span></div><div className="window-actions">{isTauri()&&<><button aria-label="Minimize" onClick={()=>nativeWindow('minimize')}><Minus size={16}/></button><button aria-label="Maximize or restore" onClick={()=>nativeWindow('toggleMaximize')}><Maximize2 size={14}/></button><button aria-label="Close" onClick={()=>nativeWindow('close')}><X size={16}/></button></>}</div></header>
 <aside className="sidebar"><nav aria-label="Main navigation">{([{r:'wardrobe',label:'Wardrobe',icon:Shirt},{r:'camera',label:'Mirror',icon:Camera},{r:'review',label:'Runway',icon:Footprints}] as const).map(({r,label,icon:Icon})=><button aria-label={label} aria-current={active===r?'page':undefined} key={r} onClick={()=>nav(r)}><Icon size={18}/><span>{label}</span></button>)}</nav><button className="settings" aria-current={active==='settings'?'page':undefined} onClick={()=>nav('settings')}><Settings size={18}/> <span>Settings</span></button><small>Research fixtures only</small></aside>
 <main><motion.div key={route} className="page" initial={{opacity:0}} animate={{opacity:1}} transition={{duration:.15}}><div className="page-title"><div>{(route==='detail'||route==='viewer')&&<button className="back" onClick={()=>nav(route==='viewer'?'detail':'wardrobe')}><ArrowLeft size={17}/> Back</button>}<h1>{title}</h1></div><button aria-label="Toggle theme" onClick={()=>setTheme(theme==='light'?'dark':'light')}>{theme==='light'?<Moon size={17}/>:<Sun size={17}/>}</button></div>
 {note&&<p role="alert">{note}</p>}
 {route==='wardrobe'&&<><div className="toolbar"><div className="actions"><button className="primary" onClick={()=>setNote('Add garment is outside this isolated research slice; no user files accessed.')}><Plus size={16}/> Add garment</button><button onClick={()=>{setQuery('');setCategory('All');setNote('Sample catalogue refreshed')}}><RefreshCw size={15}/> Refresh</button></div><label className="search"><Search size={16}/><input aria-label="Search garments" placeholder="Search wardrobe" value={query} onChange={e=>setQuery(e.target.value)}/></label></div><div className="filters" aria-label="Garment categories">{['All','Tops','Bottoms','Outerwear','Dresses','Shoes'].map(x=><button aria-pressed={category===x} key={x} onClick={()=>setCategory(x)}>{x}</button>)}</div><div className="catalogue">{garments.filter(x=>(category==='All'||x.category===category)&&x.name.toLowerCase().includes(query.toLowerCase())).map(g=><button className="garment" key={g.id} onClick={()=>{setItem(g);nav('detail')}}><img src={photo(g)} alt={g.name}/><div><strong>{g.name}</strong><small>{g.category} · Sample</small></div></button>)}</div></>}
 {route==='detail'&&<div className="detail-grid"><div className="photo-panel panel padless"><img src={photo(item)} alt={item.name}/></div><section className="stack"><div className="panel"><span className="eyebrow">{item.category}</span><h2>{item.name}</h2><p>From the existing debug catalogue. No user data is read or written.</p><div className="actions"><button className="primary" onClick={()=>nav('viewer')}><Box size={16}/> View 3D fixture</button><button onClick={()=>nav('camera')}><Camera size={16}/> Mirror probe</button></div></div><div className="panel"><h3>Garment information</h3><p>Original photo · Demo fixture</p><p>3D does not reconstruct this item.</p></div></section></div>}
 {route==='review'&&<Review/>}{route==='camera'&&<RuntimeCamera/>}{route==='viewer'&&<Suspense fallback={<p role="status">Loading renderer…</p>}><Viewer/></Suspense>}
 {route==='settings'&&<div className="panel"><h2>Appearance</h2><div className="actions"><button aria-pressed={theme==='light'} onClick={()=>setTheme('light')}>Light</button><button aria-pressed={theme==='dark'} onClick={()=>setTheme('dark')}>Dark</button></div><h2>Runtime diagnostics</h2><p><Activity size={16}/> Shell: {isTauri()?'Tauri':'Browser-only'}</p><p>Secure context: {String(window.isSecureContext)}</p><p>Fixtures only; no backend, token storage, production data or release actions are connected.</p></div>}
 </motion.div></main></div></MotionConfig>
}
createRoot(document.getElementById('root')!).render(<App/>);
