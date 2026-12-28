import { useEffect, useRef, useState, type RefObject } from 'react'
import * as THREE from 'three'
import { GLTFLoader } from 'three/addons/loaders/GLTFLoader.js'
import { OrbitControls } from 'three/addons/controls/OrbitControls.js'

export default function Viewer({
  model,
  alignment,
  controls,
  fail,
}: {
  model: string
  alignment: { x: number; y: number; scale: number }
  controls: RefObject<(v: string) => void>
  fail: (message: string) => void
}) {
  const host = useRef<HTMLDivElement>(null)
  const [status, set] = useState('Loading model…')
  useEffect(() => {
    const element = host.current!
    let renderer: THREE.WebGLRenderer
    try {
      renderer = new THREE.WebGLRenderer({ antialias: true, alpha: true })
    } catch {
      fail('Graphics unavailable')
      return
    }
    const scene = new THREE.Scene(),
      camera = new THREE.PerspectiveCamera(42, 1, 0.1, 30)
    let disposed = false
    camera.position.set(0, 0.1, 3.5)
    renderer.setPixelRatio(Math.min(1.5, devicePixelRatio))
    element.appendChild(renderer.domElement)
    const orbit = new OrbitControls(camera, renderer.domElement)
    orbit.minDistance = 1
    orbit.maxDistance = 9
    orbit.update()
    orbit.saveState()
    scene.add(new THREE.HemisphereLight(0xffffff, 0x373a45, 2))
    const light = new THREE.DirectionalLight(0xffffff, 3)
    light.position.set(3, 4, 4)
    scene.add(light)
    const draw = () => {
      if (!disposed) renderer.render(scene, camera)
    }
    const resize = new ResizeObserver(() => {
      const w = element.clientWidth,
        h = element.clientHeight
      if (w && h) {
        renderer.setSize(w, h)
        camera.aspect = w / h
        camera.updateProjectionMatrix()
        draw()
      }
    })
    resize.observe(element)
    orbit.addEventListener('change', draw)
    controls.current = (view) => {
      if (view === 'Reset') orbit.reset()
      else if (view.startsWith('Zoom'))
        camera.position
          .sub(orbit.target)
          .multiplyScalar(view === 'Zoom in' ? 0.8 : 1.25)
          .add(orbit.target)
      else {
        const angle = (
          { Front: 0, Back: Math.PI, Side: Math.PI / 2, '3/4': Math.PI / 4 } as Record<string, number>
        )[view]
        orbit.target.set(0, 0, 0)
        camera.position.set(3.5 * Math.sin(angle), 0.1, 3.5 * Math.cos(angle))
      }
      orbit.update()
      draw()
    }
    const loss = (e: Event) => {
      e.preventDefault()
      fail('Graphics context lost')
    }
    renderer.domElement.addEventListener('webglcontextlost', loss)
    const dispose = (obj: THREE.Object3D) =>
      obj.traverse((child) => {
        if (child instanceof THREE.Mesh) {
          child.geometry.dispose()
          for (const mat of [child.material].flat()) {
            Object.values(mat).forEach((v) => {
              if (v instanceof THREE.Texture) v.dispose()
            })
            mat.dispose()
          }
        }
      })
    new GLTFLoader().load(
      '/fixtures/' + model + '.glb',
      (g) => {
        if (disposed) {
          dispose(g.scene)
          return
        }
        const bounds = new THREE.Box3().setFromObject(g.scene)
        const center = bounds.getCenter(new THREE.Vector3())
        const size = bounds.getSize(new THREE.Vector3())
        const scale = (2 * alignment.scale) / Math.max(size.x, size.y, size.z)
        g.scene.scale.setScalar(scale)
        g.scene.position.copy(center).multiplyScalar(-scale)
        g.scene.position.x += alignment.x / 250
        g.scene.position.y -= alignment.y / 250
        scene.add(g.scene)
        draw()
        set('Model ready')
      },
      (e) => {
        if (!disposed && e.total) set('Loading · ' + Math.round((e.loaded / e.total) * 100) + '%')
      },
      () => {
        if (!disposed) fail('Model loading failed')
      },
    )
    return () => {
      disposed = true
      resize.disconnect()
      orbit.dispose()
      dispose(scene)
      renderer.domElement.removeEventListener('webglcontextlost', loss)
      renderer.dispose()
      renderer.forceContextLoss()
      renderer.domElement.remove()
      controls.current = () => {}
    }
  }, [model])
  return (
    <>
      <div className="viewport" ref={host} />
      <small role="status">{status}</small>
    </>
  )
}
