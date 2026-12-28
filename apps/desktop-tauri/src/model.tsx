import { useState, useEffect, useRef, lazy, Suspense } from 'react'
import { Button, Heading, Panel, Progress, Empty } from './ui'
import { supported } from './domain'
import type { App } from './app'
const Viewer = lazy(() => import('./viewer'))

export default function Model({ app }: { app: App }) {
  const g = app.item!
  const { alignment } = app
  const [original, setOriginal] = useState(false)
  const [failure, fail] = useState('')
  const [version, retry] = useState(0)
  const [full, setFull] = useState(false)
  const [hide, setHide] = useState(false)
  const box = useRef<HTMLDivElement>(null)
  const controls = useRef<(view: string) => void>(() => {})
  useEffect(() => {
    const change = () => setFull(!!document.fullscreenElement)
    document.addEventListener('fullscreenchange', change)
    return () => document.removeEventListener('fullscreenchange', change)
  }, [])
  useEffect(() => {
    if (app.route !== 'preparing' || app.demo) return
    const controller = new AbortController()
    fetch('/fixtures/' + app.template.toLowerCase() + '.glb', { signal: controller.signal })
      .then((res) => {
        if (!res.ok) throw Error('Example model unavailable')
        return res.arrayBuffer()
      })
      .then(() => {
        if (!controller.signal.aborted) app.move(['wardrobe', 'detail', 'viewer'])
      })
      .catch((error) => {
        if (!controller.signal.aborted) fail(String(error))
      })
    return () => controller.abort()
  }, [app.route])
  const photo = (
    <div className="preview">
      <img src={g.photo} alt={g.name} />
    </div>
  )
  if (app.route === 'setup') {
    return (
      <>
        <Heading title="3D garment setup" meta={g.name} back={app.back} />
        <div className="split">
          {photo}
          {!supported(g) ? (
            <Empty title="Unsupported garment">
              <Button onClick={app.back}>Back to garment</Button>
            </Empty>
          ) : (
            <Panel title="Compatible template">
              <div className="row">
                {['Shirt', 'Blazer', 'Trousers', 'Dress'].map((t) => (
                  <Button key={t} active={app.template === t} onClick={() => app.setTemplate(t)}>
                    {t}
                  </Button>
                ))}
              </div>
              <h2>Template alignment</h2>
              {(['x', 'y', 'scale'] as const).map((key) => (
                <label key={key}>
                  {key === 'scale' ? 'Scale' : key === 'x' ? 'Horizontal offset' : 'Vertical offset'} ·{' '}
                  {key === 'scale' ? Math.round(alignment[key] * 100) + '%' : alignment[key] + ' px'}
                  <input
                    type="range"
                    min={key === 'scale' ? 0.5 : -50}
                    max={key === 'scale' ? 1.5 : 50}
                    step={key === 'scale' ? 0.01 : 1}
                    value={alignment[key]}
                    onChange={(e) => app.setAlignment({ ...alignment, [key]: Number(e.target.value) })}
                  />
                </label>
              ))}
              <Button onClick={() => app.setAlignment({ x: 0, y: 0, scale: 1 })}>Reset alignment</Button>
              <p>Approximate example geometry. The original photo stays available for comparison.</p>
              <Button primary onClick={() => app.go('preparing')}>
                Prepare example
              </Button>
            </Panel>
          )}
        </div>
      </>
    )
  }
  if (app.route === 'preparing' && failure)
    return <Empty title={failure}><Button onClick={app.back}>Back to setup</Button></Empty>
  if (app.route === 'preparing')
    return (
      <Progress
        title="Preparing 3D example"
        simulate={app.demo}
        steps={['Load template', 'Prepare material', 'Open viewer']}
        cancel={app.back}
        finish={() => app.move(['wardrobe', 'detail', 'viewer'])}
      />
    )
  const issue =
    failure ||
    (['Graphics unavailable', 'Unsupported garment', 'Generation failed', 'Missing asset'].includes(app.sim)
      ? app.sim
      : '')
  const model = app.template.toLowerCase()
  return (
    <>
      <Heading title="3D garment viewer" meta={g.name} back={app.back}>
        <Button onClick={() => setOriginal(!original)}>{original ? 'View model' : 'Original photo'}</Button>
        <Button onClick={() => setHide(!hide)}>{hide ? 'Show inspector' : 'Hide inspector'}</Button>
      </Heading>
      <div ref={box} className={'model ' + (full ? 'full' : '')}>
        <div className="stack">
          {original ? (
            photo
          ) : issue ? (
            <Empty title={issue}>
              {photo}
              <Button
                onClick={() => {
                  fail('')
                  retry(version + 1)
                  if (app.sim) app.inspect('viewer')
                }}
              >
                Retry
              </Button>
            </Empty>
          ) : (
            <Suspense fallback={<Empty title="Loading renderer…" />}>
              <Viewer key={version} model={model} alignment={alignment} controls={controls} fail={fail} />
            </Suspense>
          )}
          {!original && !issue && (
            <div className="row">
              {['Front', 'Back', 'Side', '3/4', 'Zoom in', 'Zoom out', 'Reset'].map((v) => (
                <Button key={v} onClick={() => controls.current(v)}>
                  {v}
                </Button>
              ))}
            </div>
          )}
          <Button
            onClick={() => {
              if (full) document.exitFullscreen()
              else box.current?.requestFullscreen().catch(() => app.setError('Fullscreen unavailable'))
            }}
          >
            {full ? 'Exit fullscreen' : 'Fullscreen'}
          </Button>
        </div>
        {!hide && (
          <Panel title={app.template + ' · Example'}>
            <p>Drag to rotate, scroll to zoom, right-drag to pan.</p>
            <p>
              Geometry and unseen surfaces are approximate. This is a template, without reconstruction or fit
              prediction.
            </p>
            {photo}
          </Panel>
        )}
      </div>
    </>
  )
}
