import { useEffect, useRef, useState } from 'react'
import type { App } from './app'
import { eligible, filter } from './domain'
import { Button, Heading, Panel, Empty } from './ui'
import { Filters, Tile } from './wardrobe'

export function stop(stream?: MediaStream) {
  stream?.getTracks().forEach((t) => t.stop())
}
function Camera({ app }: { app: App }) {
  const video = useRef<HTMLVideoElement>(null)
  const stream = useRef<MediaStream | undefined>(undefined)
  const generation = useRef(0)
  const [devices, setDevices] = useState<MediaDeviceInfo[]>([])
  const [device, setDevice] = useState('')
  const [status, setStatus] = useState('')
  const [pending, setPending] = useState(false)
  const [ready, setReady] = useState(false)
  const [simulated, simulate] = useState(app.demo && app.route !== 'permission')
  function release() {
    generation.current++
    stop(stream.current)
    stream.current = undefined
    if (video.current) video.current.srcObject = null
  }
  function exit() {
    release()
    app.move(['mirror'])
  }
  useEffect(() => {
    function hidden() {
      if (document.hidden) exit()
    }
    document.addEventListener('visibilitychange', hidden)
    window.addEventListener('pagehide', release)
    return () => {
      document.removeEventListener('visibilitychange', hidden)
      window.removeEventListener('pagehide', release)
      release()
    }
  }, [])
  async function start(id = device) {
    release()
    const ticket = generation.current
    setPending(true)
    setReady(false)
    simulate(false)
    setStatus('')
    try {
      if (!navigator.mediaDevices?.getUserMedia) throw Error('Camera unavailable on this device.')
      const media = await navigator.mediaDevices.getUserMedia({
        audio: false,
        video: { width: { ideal: 640 }, height: { ideal: 480 }, ...(id ? { deviceId: { exact: id } } : {}) },
      })
      if (ticket !== generation.current) {
        stop(media)
        return
      }
      stream.current = media
      if (video.current) video.current.srcObject = media
      media.getVideoTracks()[0].addEventListener(
        'ended',
        () => {
          if (ticket === generation.current) {
            release()
            setReady(false)
            setStatus('Camera disconnected. Retry or select another device.')
          }
        },
        { once: true },
      )
      setReady(true)
      const found = await navigator.mediaDevices.enumerateDevices()
      if (ticket === generation.current) setDevices(found.filter((d) => d.kind === 'videoinput'))
    } catch (e) {
      if (ticket === generation.current) {
        release()
        setReady(false)
        setStatus(
          e instanceof DOMException && e.name === 'NotAllowedError'
            ? 'Camera permission denied. Enable access in Windows privacy settings.'
            : 'Camera unavailable. Check the device and try again.',
        )
      }
    } finally {
      if (ticket === generation.current || !stream.current) setPending(false)
    }
  }
  const g = app.item!
  const live = app.route === 'live'
  const permission = app.route === 'permission'
  return (
    <>
      <Heading
        title={
          permission
            ? 'Camera permission & device selection'
            : live
              ? 'Live Mirror'
              : 'Body tracking calibration'
        }
        back={exit}
      >
        <Button onClick={exit}>Stop</Button>
      </Heading>
      <div className="split">
        <div className="camera">
          <video ref={video} muted autoPlay playsInline hidden={simulated} />
          {simulated && <img className="feed" src="/fixtures/studio.webp" alt="Simulated studio preview" />}
          {(ready || simulated) && <div className="guide">{live && <img src={g.photo} alt={g.name} />}</div>}
          {!ready && !simulated && <span>{pending ? 'Requesting access…' : 'Camera off'}</span>}
        </div>
        <Panel title={permission ? 'Webcam permission' : live ? g.name : 'Alignment check'}>
          <p>Frames stay on this device. They are never saved or uploaded.</p>
          {status && <p role="alert">{status}</p>}
          {permission && (
            <>
              <label>
                Webcam
                <select
                  value={device}
                  onChange={(e) => {
                    setDevice(e.target.value)
                    start(e.target.value)
                  }}
                >
                  <option value="">Default webcam</option>
                  {devices.map((d, i) => (
                    <option value={d.deviceId} key={d.deviceId}>
                      {d.label || 'Camera ' + (i + 1)}
                    </option>
                  ))}
                </select>
              </label>
              <Button primary disabled={pending} onClick={() => start()}>
                {status ? 'Retry' : 'Allow webcam'}
              </Button>
              {app.demo && (
                <Button
                  onClick={() => {
                    release()
                    simulate(true)
                    setStatus('')
                    app.go('calibration')
                  }}
                >
                  Use simulated preview
                </Button>
              )}
              {ready && <Button onClick={() => app.go('calibration')}>Calibrate</Button>}
            </>
          )}
          {!permission && (
            <>
              <small>{simulated ? 'Simulated camera · ' : ''}Fixed placement · tracking unavailable</small>
              <p>Stand centered 1.5–2.2 m away. Keep shoulders level and waist visible in even light.</p>
              {!live ? (
                <Button primary disabled={!ready && !simulated} onClick={() => app.go('live')}>
                  Start live preview
                </Button>
              ) : (
                <div className="row">
                  {app.data.garments.filter(eligible).map((item) => (
                    <Button key={item.id} active={item.id === g.id} onClick={() => app.setItem(item)}>
                      {item.name}
                    </Button>
                  ))}
                </div>
              )}
              {!ready && !simulated && <Button onClick={() => start()}>Retry camera</Button>}
            </>
          )}
        </Panel>
      </div>
    </>
  )
}
export default function Mirror({ app }: { app: App }) {
  if (app.sim) {
    const messages: Record<string, string> = {
      'No webcam': 'Connect a webcam and retry.',
      'Permission denied': 'Allow camera access in Windows privacy settings.',
      'Low light': 'Use even front lighting.',
      'Multiple people': 'Keep one person in frame.',
      'Tracking lost': 'Step back until your shoulders and waist are visible.',
      'Reduced performance': 'Use a lower quality preview.',
    }
    return (
      <Empty title={app.sim}>
        <p>{messages[app.sim]}</p>
        <Button onClick={() => app.inspect('permission')}>Retry camera</Button>
        <Button onClick={() => app.inspect('mirror')}>Back to garments</Button>
      </Empty>
    )
  }
  if (app.route !== 'mirror') return <Camera app={app} />
  const list = filter(app.data.garments, app.query, app.category)
  const ready = list.filter(eligible)
  return (
    <>
      <Heading title="Mirror" meta={ready.length + ' ready'}>
        <Button primary disabled={!app.item || !eligible(app.item)} onClick={() => app.go('permission')}>
          Camera setup
        </Button>
      </Heading>
      <Filters app={app} />
      {list.length === 0 && (
        <Empty title="No matching garments">
          <Button
            onClick={() => {
              app.setCategory('All')
              app.setQuery('')
            }}
          >
            Clear filters
          </Button>
        </Empty>
      )}
      {['Ready to preview', 'Needs anchors', 'Not supported yet'].map((name, i) => {
        const items = list.filter(
          (g) => (eligible(g) ? 0 : ['Tops', 'Outerwear'].includes(g.category) ? 1 : 2) === i,
        )
        return (
          items.length > 0 && (
            <section key={name}>
              <h2>{name}</h2>
              <div className="grid-list">
                {items.map((g) => (
                  <Tile
                    key={g.id}
                    g={g}
                    selected={g.id === app.item?.id}
                    choose={() => {
                      app.setItem(g)
                      if (i === 0) app.go('permission')
                      else if (i === 1) app.go('anchors')
                      else app.setError('Mirror supports verified tops and outerwear only.')
                    }}
                  />
                ))}
              </div>
            </section>
          )
        )
      })}
    </>
  )
}
