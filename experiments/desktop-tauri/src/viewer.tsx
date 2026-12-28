import {useEffect,useRef,useState} from 'react';
import * as THREE from 'three';
import {GLTFLoader} from 'three/addons/loaders/GLTFLoader.js';
import {OrbitControls} from 'three/addons/controls/OrbitControls.js';
export default function Viewer(){
 const host=useRef<HTMLDivElement>(null);const reset=useRef<()=>void>(()=>{});const [status,setStatus]=useState('Loading local GLB…');
 useEffect(()=>{
  if(!host.current)return;
  const element=host.current;let renderer:THREE.WebGLRenderer;
  try{renderer=new THREE.WebGLRenderer({antialias:true});}catch(e){setStatus('WebGL unavailable. Return to original photo.');return}
  const started=performance.now(),scene=new THREE.Scene(),camera=new THREE.PerspectiveCamera(42,1,.1,30);
  let disposed=false;camera.position.set(0,0.2,3.2);renderer.setPixelRatio(Math.min(1.5,devicePixelRatio));renderer.setClearColor(0x242427);
  element.appendChild(renderer.domElement);const controls=new OrbitControls(camera,renderer.domElement);
  controls.enableDamping=false;controls.target.set(0,0,0);controls.update();controls.saveState();
  scene.add(new THREE.HemisphereLight(0xffffff,0x373a45,2));const key=new THREE.DirectionalLight(0xffffff,3);key.position.set(3,4,4);scene.add(key);
  const render=()=>{if(!disposed)renderer.render(scene,camera)};
  function size(){const w=element.clientWidth,h=element.clientHeight;if(w&&h){renderer.setSize(w,h);camera.aspect=w/h;camera.updateProjectionMatrix();render()}}
  const observer=new ResizeObserver(size);observer.observe(element);controls.addEventListener('change',render);
  reset.current=()=>{controls.reset();render()};
  const loss=(e:Event)=>{e.preventDefault();setStatus('Graphics context lost. Return to the original photo and reopen.')};renderer.domElement.addEventListener('webglcontextlost',loss);
  const disposeObject=(obj:THREE.Object3D)=>obj.traverse(child=>{if(child instanceof THREE.Mesh){child.geometry.dispose();const mats=Array.isArray(child.material)?child.material:[child.material];mats.forEach((m:THREE.Material)=>m.dispose())}});
  new GLTFLoader().load('/fixtures/shirt.glb',g=>{if(disposed){disposeObject(g.scene);return}scene.add(g.scene);render();setStatus('GLB rendered • '+Math.round(performance.now()-started)+' ms first draw (single run, diagnostic)')},undefined,()=>{if(!disposed)setStatus('GLB load failed. Original photo remains available.')});
  size();
  return()=>{disposed=true;observer.disconnect();controls.dispose();disposeObject(scene);renderer.domElement.removeEventListener('webglcontextlost',loss);renderer.dispose();renderer.forceContextLoss();renderer.domElement.remove();reset.current=()=>{}}
 },[]);
 return <section className="stack"><div className="viewport" ref={host}/><div className="actions"><button onClick={()=>reset.current()}>Reset view</button></div><p role="status">{status}</p><p>Original synthetic shirt GLB; drag to orbit and scroll to zoom. This is a rendering test, not a real garment reconstruction.</p></section>
}
