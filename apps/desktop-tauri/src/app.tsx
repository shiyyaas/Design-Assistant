import { useState, useEffect, useRef, lazy, Suspense, type ReactNode } from 'react'
import { AnimatePresence, MotionConfig, motion } from 'motion/react'
import { isTauri } from '@tauri-apps/api/core'
import { getCurrentWindow } from '@tauri-apps/api/window'
import { Shell } from './shell'
import { Button, Dialog, Empty, Splash } from './ui'
import { frames, boards, preference, type Route } from './frames'
import { type Collection, type Garment, type Look, type Run, type Mode } from './domain'
import { Library } from './repository'
import { engine as worker, forget, install as installModels, readiness, type Readiness } from './local'
import { Wardrobe } from './wardrobe'
import { Modes } from './modes'
import { samples } from './demo'
const Runway = lazy(() => import('./runway'))
const Mirror = lazy(() => import('./mirror'))
const Model = lazy(() => import('./model'))

export type App = ReturnType<typeof useApp>
function useApp() {
  const [stack, setStack] = useState<Route[]>(['choose'])
  const [library, setLibrary] = useState<Library>()
  const [data, setData] = useState<Collection>({ garments: [], looks: [], runs: [] })
  const [item, setItem] = useState<Garment>()
  const [look, setLook] = useState<Look>()
  const [run, setRun] = useState<Run>()
  const [file, setFile] = useState<File>()
  const [replacement, setReplacement] = useState<File>()
  const [query, setQuery] = useState('')
  const [category, setCategory] = useState('All')
  const [status, setStatus] = useState('')
  const [error, setError] = useState('')
  const [theme, setTheme] = useState(localStorage.getItem(preference('theme')) || 'light')
  const [dialog, setDialog] = useState<ReactNode>()
  const [busy, setBusy] = useState(false)
  const [dirty, setDirty] = useState(false)
  const [sim, setSim] = useState('')
  const [preview, setPreview] = useState(false)
  const [engine, setEngine] = useState<Readiness | null>()
  const [inspection, setInspection] = useState(0)
  const [capture, setCapture] = useState('flat')
  const [template, setTemplate] = useState('Shirt')
  const [alignment, setAlignment] = useState({ x: 0, y: 0, scale: 1 })
  const job = useRef(0)
  const route = stack.at(-1)!
  const demo = library?.mode === 'Demo'
  function refreshEngine() {
    forget()
    worker()
      .then((value) => (value ? readiness() : null))
      .then((value) => setEngine(value))
      .catch(() => setEngine(null))
  }
  useEffect(() => {
    refreshEngine()
  }, [])
  function setupModels() {
    task(
      async () => {
        let state = await installModels()
        setEngine(state)
        while (state.install.state === 'running') {
          await new Promise((resolve) => setTimeout(resolve, 1500))
          state = await readiness()
          setEngine(state)
        }
        if (state.install.state === 'failed') throw Error(state.install.error || 'Model setup failed.')
        return state
      },
      () => setStatus('Local processing ready'),
    )
  }
  useEffect(() => {
    document.documentElement.dataset.theme = theme
    localStorage.setItem(preference('theme'), theme)
  }, [theme])
  useEffect(() => () => library?.dispose(), [library])
  function cancel() {
    job.current++
    setBusy(false)
    setError('')
  }
  function move(next: Route[], state = '') {
    cancel()
    setStatus('')
    setSim(state)
    setDirty(false)
    setDialog(undefined)
    if (!next.includes('edit') && !next.includes('review')) setReplacement(undefined)
    setStack(next)
  }
  function confirm(title: string, body: string, action: () => void, label = 'Confirm') {
    setDialog(
      <Dialog title={title} close={() => setDialog(undefined)}>
        <p>{body}</p>
        <div className="row">
          <Button onClick={() => setDialog(undefined)}>Cancel</Button>
          <Button
            primary
            onClick={() => {
              setDialog(undefined)
              action()
            }}
          >
            {label}
          </Button>
        </div>
      </Dialog>,
    )
  }
  function leave(action: () => void) {
    if (dirty) confirm('Discard edits?', 'Your unsaved changes will be lost.', action, 'Discard')
    else if (busy)
      confirm('Cancel processing?', 'Stop waiting for this job and leave the screen?', action, 'Cancel job')
    else action()
  }
  function go(next: Route, root = false) {
    leave(() => {
      if (root) setPreview(false)
      move(root ? [next] : [...stack, next])
    })
  }
  function back() {
    if (route === 'anchors' && (stack.at(-2) === 'edit' || stack.at(-2) === 'review')) {
      move(stack.slice(0, -1))
      setDirty(true)
      return
    }
    leave(() => move(stack.length > 1 ? stack.slice(0, -1) : [library ? 'wardrobe' : 'choose']))
  }
  async function task<T>(work: () => Promise<T>, done: (result: T) => void) {
    const ticket = ++job.current
    setBusy(true)
    setError('')
    try {
      const result = await work()
      if (ticket === job.current) {
        setBusy(false)
        done(result)
      }
    } catch (err) {
      if (ticket === job.current) {
        setError(String(err))
        setBusy(false)
      }
    }
  }
  function activate(mode: Mode, url = '') {
    setPreview(false)
    const repo = new Library(mode, url)
    task(
      () => repo.load(),
      (value) => {
        setLibrary(repo)
        setData(value)
        setQuery('')
        setCategory('All')
        setFile(undefined)
        setItem(undefined)
        setLook(undefined)
        setRun(undefined)
        localStorage.setItem(preference('mode'), JSON.stringify({ mode, url }))
        move(['wardrobe'])
      },
    )
  }
  const previousKey = preference('demo-previous')
  function enterDemo() {
    const current = localStorage.getItem(preference('mode'))
    if (!current) localStorage.removeItem(previousKey)
    else if ((JSON.parse(current) as { mode: Mode }).mode !== 'Demo') localStorage.setItem(previousKey, current)
    activate('Demo')
  }
  function leaveDemo() {
    setPreview(false)
    setLibrary(undefined)
    setData({ garments: [], looks: [], runs: [] })
    setFile(undefined)
    setItem(undefined)
    setLook(undefined)
    setRun(undefined)
    setQuery('')
    setCategory('All')
    setStatus('')
    setError('')
    setSim('')
    localStorage.removeItem(preference('mode'))
    move(['choose'])
  }
  function exitDemo() {
    const saved = localStorage.getItem(previousKey)
    const restored = saved ? (JSON.parse(saved) as { mode: Mode; url?: string }) : undefined
    if (restored && restored.mode !== 'Demo') activate(restored.mode, restored.url ?? '')
    else leaveDemo()
  }
  useEffect(() => {
    const prev = localStorage.getItem(preference('mode'))
    if (prev) {
      const { mode, url } = JSON.parse(prev)
      activate(mode, url)
    }
  }, [])
  function save(next: Collection, after: () => void) {
    task(
      () => library!.save(next),
      () => {
        setData(next)
        after()
      },
    )
  }
  function reset() {
    confirm(
      'Reset demo data?',
      'Restore the sample wardrobe, looks and sessions. Your demo edits will be removed.',
      () => {
        task(
          () => library!.reset(),
          (value) => {
            setData(value)
            setQuery('')
            setCategory('All')
            move(['wardrobe'])
          },
        )
      },
      'Reset demo',
    )
  }
  function inspect(next: Route, state = '') {
    setPreview(true)
    setInspection((n) => n + 1)
    const fixture = samples()
    const g = data.garments.find((x) => x.id === 'blazer') ?? fixture.garments[1]
    setItem(['live', 'permission', 'calibration'].includes(next) ? fixture.garments[0] : g)
    setLook(data.looks.find((l) => l.items.some((p) => p.garment_id === 'missing')) ?? fixture.looks[0])
    setRun(data.runs[0] ?? fixture.runs[0])
    setFile(undefined)
    setTemplate('Blazer')
    setAlignment({ x: 0, y: 0, scale: 1 })
    const parent: Route =
      next === 'playback' || next === 'analysis' || next === 'upload'
        ? 'runway'
        : ['live', 'permission', 'calibration'].includes(next)
          ? 'mirror'
          : ['mode', 'local', 'download', 'hosted', 'choose'].includes(next)
            ? 'settings'
            : 'wardrobe'
    move(next === parent ? [next] : [parent, next], state)
    if (state === 'Delete garment')
      confirm(
        'Delete this garment?',
        'The garment will be marked missing in saved looks.',
        () => save({ ...data, garments: data.garments.filter((x) => x.id !== g.id) }, () => inspect('wardrobe')),
        'Delete',
      )
    if (state === 'Discard edits')
      confirm('Discard changes?', 'Your edits will be lost.', () => inspect('wardrobe'), 'Discard')
    if (state === 'Cancel processing')
      confirm('Cancel processing?', 'Stop preparing this example?', () => inspect('setup'), 'Cancel job')
    if (state === 'Delete all garments')
      confirm(
        'Delete all garments?',
        'Remove demo garments and their photos?',
        () => save({ ...data, garments: [] }, () => inspect('wardrobe')),
        'Delete all',
      )
    if (state === 'Delete all videos')
      confirm(
        'Delete all runway videos?',
        'Remove the clips and their observations?',
        () => save({ ...data, runs: [] }, () => inspect('runway')),
        'Delete all',
      )
    if (state === 'Delete session')
      confirm(
        'Delete this practice session?',
        'Remove the clip and its observations?',
        () => save({ ...data, runs: data.runs.slice(1) }, () => inspect('runway')),
        'Delete now',
      )
    if (state === 'Saved') setStatus('Garment saved')
    if (state === 'Offline' || state === 'Service unavailable' || state === 'Connection failed')
      setError(
        state === 'Offline'
          ? 'Network unavailable. Your demo collection remains available offline.'
          : 'Service unavailable. Check the connection and retry.',
      )
  }
  function inspector() {
    setDialog(
      <Dialog title="Demo screen inspector" close={() => setDialog(undefined)}>
        <div className="row">
          <Button onClick={reset}>Reset demo</Button>
          <Button onClick={() => setTheme(theme === 'dark' ? 'light' : 'dark')}>Toggle theme</Button>
        </div>
        <div className="inspector">
          {frames.map(([key, name]) => (
            <Button key={key} onClick={() => inspect(key)}>
              {name}
            </Button>
          ))}
        </div>
      </Dialog>,
    )
  }
  return {
    route,
    parent: stack.at(-2),
    library,
    data,
    item,
    look,
    run,
    file,
    query,
    category,
    theme,
    dialog,
    status,
    error,
    busy,
    demo,
    sim,
    capture,
    template,
    preview,
    setTheme,
    setData,
    replacement,
    setReplacement,
    setDialog,
    setStatus,
    setError,
    setItem,
    setLook,
    setRun,
    setFile,
    setQuery,
    setCategory,
    setDirty,
    setCapture,
    setTemplate,
    inspection,
    alignment,
    setAlignment,
    go,
    back,
    move,
    task,
    save,
    activate,
    enterDemo,
    exitDemo,
    reset,
    confirm,
    inspect,
    inspector,
    cancel,
    engine,
    refreshEngine,
    setupModels,
  }
}
function Board({ app }: { app: App }) {
  const board = app.route as keyof typeof boards
  const names: readonly string[] = boards[board]
  const target: Record<keyof typeof boards, Route> = {
    wardrobeStates: 'wardrobe',
    runwayStates: 'runway',
    mirrorStates: 'mirror',
    viewerStates: 'viewer',
    generalStates: 'settings',
  }
  return (
    <div className="stack">
      <h1>{frames.find((f) => f[0] === board)?.[1]}</h1>
      <div className="inspector">
        {names.map((name) => (
          <Button
            key={name}
            onClick={() => app.inspect(name === 'Connection failed' ? 'hosted' : target[board], name)}
          >
            {name}
          </Button>
        ))}
      </div>
      <Button onClick={app.inspector}>All screens</Button>
    </div>
  )
}
export function Application() {
  const app = useApp()
  const { route, dialog, sim, library } = app
  const [splash, setSplash] = useState(true)
  useEffect(() => {
    if (isTauri()) {
      const win = getCurrentWindow()
      win.show().catch(() => win.setDecorations(true).then(() => win.show()))
    }
  }, [])
  useEffect(() => {
    const keyboard = (event: KeyboardEvent) => {
      if (dialog || event.defaultPrevented) return
      if (event.key === 'Escape' && route !== 'choose' && !document.fullscreenElement) app.back()
      if (event.ctrlKey && route === 'wardrobe' && event.key.toLowerCase() === 'k') {
        event.preventDefault()
        document.querySelector<HTMLInputElement>('.search input')?.focus()
      }
      if (event.ctrlKey && route === 'wardrobe' && event.key.toLowerCase() === 'n') {
        event.preventDefault()
        app.setFile(undefined)
        app.go('import')
      }
      if (event.ctrlKey && route === 'runway' && event.key.toLowerCase() === 'u') {
        event.preventDefault()
        app.setFile(undefined)
        app.go('upload')
      }
      if (event.ctrlKey && ['1', '2', '3', '4'].includes(event.key) && library) {
        event.preventDefault()
        app.go((['wardrobe', 'mirror', 'runway', 'settings'] as const)[Number(event.key) - 1], true)
      }
    }
    window.addEventListener('keydown', keyboard)
    return () => window.removeEventListener('keydown', keyboard)
  })
  const view =
    route in boards ? (
      <Board app={app} />
    ) : ['choose', 'local', 'download', 'hosted', 'settings', 'mode'].includes(route) ? (
      <Modes app={app} />
    ) : ['runway', 'upload', 'analysis', 'playback'].includes(route) ? (
      <Runway app={app} />
    ) : ['mirror', 'permission', 'calibration', 'live'].includes(route) ? (
      <Mirror app={app} />
    ) : ['setup', 'preparing', 'viewer'].includes(route) ? (
      <Model app={app} />
    ) : (
      <Wardrobe app={app} />
    )
  return (
    <MotionConfig reducedMotion="user">
      <Shell route={route} mode={library?.mode || ''} go={(r) => app.go(r, true)} inspect={app.inspector}>
        {app.error && (
          <div role="alert" className="notice">
            {app.error}
            <Button onClick={() => app.setError('')}>Dismiss</Button>
          </div>
        )}
        {app.status && (
          <div role="status" className="notice">
            {app.status}
            <Button onClick={() => app.setStatus('')}>Dismiss</Button>
          </div>
        )}
        {sim && (
          <div className="notice" role="status">
            Demo · {sim}
            <Button onClick={() => app.inspect(route)}>Retry</Button>
            <Button onClick={app.inspector}>Inspector</Button>
          </div>
        )}
        <motion.div
          initial={{ opacity: 0 }}
          animate={{ opacity: 1 }}
          transition={{ duration: 0.14 }}
          className="page"
        >
          <Suspense key={app.inspection} fallback={<Empty title="Loading…" />}>
            {view}
          </Suspense>
        </motion.div>
      </Shell>
      {dialog}
      <AnimatePresence>{splash && <Splash done={() => setSplash(false)} />}</AnimatePresence>
    </MotionConfig>
  )
}
