import { useEffect, useRef, useState } from 'react'
import { Play, Pause, RotateCcw, RotateCw, Trash2, Upload } from 'lucide-react'
import { clock, week, type Run } from './domain'
import { Button, Heading, Panel, Progress, Empty } from './ui'
import { Drop, usePreview } from './wardrobe'
import type { App } from './app'

function remove(app: App, run: Run) {
  app.confirm(
    'Delete clip?',
    'Remove the clip and its analysis now?',
    () =>
      app.task(
        () => app.library!.remove(run.id, true),
        () => {
          app.save({ ...app.data, runs: app.data.runs.filter((r) => r.id !== run.id) }, () =>
            app.move(['runway']),
          )
        },
      ),
    'Delete',
  )
}
function History({ app }: { app: App }) {
  const list = app.sim === 'No sessions' ? [] : app.data.runs.filter((run) => Date.now() - run.created < week)
  const upload = () => {
    app.setFile(undefined)
    app.go('upload')
  }
  if (['Expired clip', 'Unsupported clip', 'Analysis failed', 'Insufficient visibility'].includes(app.sim))
    return (
      <Empty title={app.sim}>
        <p>
          {app.sim === 'Expired clip'
            ? 'This clip exceeded the seven-day retention period.'
            : 'Choose a steady clip with one person fully visible.'}
        </p>
        <Button onClick={upload}>Choose another video</Button>
        <Button onClick={() => app.inspect('runway')}>Retry</Button>
      </Empty>
    )
  return (
    <>
      <Heading title="Runway" meta={list.length + ' sessions · 7-day retention'}>
        <Button primary onClick={upload}>
          <Upload />
          Upload video
        </Button>
      </Heading>
      {app.sim === 'Loading sessions' ? (
        <div className="skeleton" />
      ) : !list.length ? (
        <Empty title="No practice sessions yet">
          <Button onClick={upload}>Upload clip</Button>
        </Empty>
      ) : (
        list.map((run, i) => (
          <section key={run.id}>
            {i < 2 && <h2>{i ? 'Previous sessions' : 'Latest analysis'}</h2>}
            <div className={'session ' + (i ? 'small' : '')}>
              <img src={run.sample ? '/fixtures/studio.webp' : undefined} alt="" />
              <div className="stack">
                <small>
                  {new Date(run.created).toLocaleDateString()} · Expires in{' '}
                  {Math.max(0, Math.ceil((run.created + week - Date.now()) / 86400000))} days
                </small>
                <h2>{run.name}</h2>
                <p>
                  {run.sample ? 'Simulated · ' : ''}
                  {run.events.length} observations
                </p>
                <div className="row">
                  <Button
                    primary
                    onClick={() => {
                      app.setRun(run)
                      app.go('playback')
                    }}
                  >
                    Open review
                  </Button>
                  <Button onClick={() => remove(app, run)}>Delete now</Button>
                </div>
              </div>
            </div>
          </section>
        ))
      )}
      <p>Clips and analyses delete after seven days.</p>
    </>
  )
}
function SelectVideo({ app }: { app: App }) {
  const src = usePreview(app.file)
  const [ready, set] = useState(false)
  return (
    <>
      <Heading title="Upload runway video" back={app.back} />
      <div className="split">
        <div className="stack">
          <Drop
            video
            accept={(file) => {
              set(false)
              if (!/\.(mov|mp4)$/i.test(file.name) || file.size > 200 * 1024 * 1024) {
                app.setError('Choose an MP4 or MOV under 200 MB.')
                return
              }
              app.setError('')
              app.setFile(file)
            }}
          />
          {src && (
            <video
              controls
              src={src}
              onError={() => app.setError('Video could not be decoded.')}
              onLoadedMetadata={(e) => {
                const duration = e.currentTarget.duration
                set(duration > 0 && duration <= 120)
                if (duration > 120) app.setError('Choose a clip up to 120 seconds.')
              }}
            />
          )}
        </div>
        <Panel title="Framing guide">
          <img src="/fixtures/studio.webp" alt="Full body visible from head to toe" />
          <p>Keep one person in frame, feet visible and the camera steady through the turn.</p>
          {app.demo && (
            <Button
              onClick={() =>
                app.task(
                  async () => new File([await (await fetch('/fixtures/walk.mp4')).blob()], 'Studio walk.mp4'),
                  app.setFile,
                )
              }
            >
              Use sample clip
            </Button>
          )}
          <Button primary disabled={!ready} onClick={() => app.go('analysis')}>
            {app.library?.mode === 'Local' && !app.engine?.ready ? 'Save clip' : 'Start analysis'}
          </Button>
        </Panel>
      </div>
    </>
  )
}
function Analysis({ app }: { app: App }) {
  function analyze() {
    if (!app.file) {
      app.move(app.demo && app.run ? ['runway', 'playback'] : ['runway', 'upload'])
      return
    }
    app.task(
      () => app.library!.analyze(app.file!),
      (run) =>
        app.save({ ...app.data, runs: [run, ...app.data.runs] }, () => {
          app.setRun(run)
          app.setFile(undefined)
          app.move(['runway', 'playback'])
        }),
    )
  }
  useEffect(() => {
    if (!app.demo) analyze()
  }, [])
  if (app.error)
    return (
      <Empty title="Analysis failed">
        <Button onClick={analyze}>Retry</Button>
        <Button onClick={app.back}>Choose another clip</Button>
      </Empty>
    )
  const local = app.library?.mode === 'Local' && !app.engine?.ready
  return (
    <Progress
      title={local ? 'Saving clip' : 'Analyzing walk'}
      steps={
        local
          ? ['Store video', 'Open playback']
          : app.library?.mode === 'Local'
            ? ['Reading footage', 'Detecting landmarks', 'Analyzing movement']
            : ['Uploading video', 'Reading footage', 'Detecting landmarks', 'Analyzing movement']
      }
      simulate={app.demo}
      finish={analyze}
      cancel={() => app.move(['runway', 'upload'])}
    />
  )
}
function Playback({ app }: { app: App }) {
  const run = app.run!
  const video = useRef<HTMLVideoElement>(null)
  const [url, setUrl] = useState(run.video)
  const [time, setTime] = useState(0)
  const [duration, setDuration] = useState(18)
  const [index, select] = useState(0)
  const [loop, setLoop] = useState(false)
  const [playing, setPlaying] = useState(false)
  const [speed, setSpeed] = useState(1)
  const [failure, fail] = useState(false)
  const moment = run.events[index]
  useEffect(() => {
    if (!url) app.task(() => app.library!.playback(run), (current) => {
      app.setRun(current)
      setUrl(current.video)
    })
  }, [])
  function seek(t: number) {
    video.current!.currentTime = Math.max(0, Math.min(duration, t))
    setTime(video.current!.currentTime)
  }
  function unseen() {
    const next = {
      ...run,
      unseen: run.unseen.includes(index) ? run.unseen.filter((x) => x !== index) : [...run.unseen, index],
    }
    app.save({ ...app.data, runs: app.data.runs.map((x) => (x.id === run.id ? next : x)) }, () =>
      app.setRun(next),
    )
  }
  return (
    <>
      <Heading
        title={run.name}
        back={app.back}
        meta={run.sample ? 'Simulated observations · animated still' : '7-day retention'}
      >
        <Button onClick={() => remove(app, run)}>
          <Trash2 />
          Delete now
        </Button>
      </Heading>
      <div className="split">
        <div className="stack">
          <video
            ref={video}
            src={url || undefined}
            playsInline
            preload="metadata"
            onError={() => fail(true)}
            onPlay={() => setPlaying(true)}
            onPause={() => setPlaying(false)}
            onLoadedMetadata={(e) => setDuration(e.currentTarget.duration)}
            onTimeUpdate={(e) => {
              const t = e.currentTarget.currentTime
              setTime(t)
              if (loop && moment && t >= moment.end) seek(moment.start)
            }}
          />
          {failure && (
            <Empty title="Playback unavailable">
              <Button
                onClick={() => {
                  fail(false)
                  video.current!.load()
                }}
              >
                Retry
              </Button>
            </Empty>
          )}
          <div className="row">
            <small>
              {clock(time)} / {clock(duration)}
            </small>
            <input
              aria-label="Seek video"
              type="range"
              min={0}
              max={duration}
              step={0.05}
              value={time}
              onChange={(e) => {
                setLoop(false)
                seek(+e.target.value)
              }}
            />
          </div>
          <div className="row">
            <Button aria-label="Back five seconds" onClick={() => seek(time - 5)}>
              <RotateCcw />
            </Button>
            <Button
              aria-label={playing ? 'Pause' : 'Play'}
              onClick={() =>
                playing ? video.current!.pause() : video.current!.play().catch(() => fail(true))
              }
            >
              {playing ? <Pause /> : <Play />}
            </Button>
            <Button aria-label="Forward five seconds" onClick={() => seek(time + 5)}>
              <RotateCw />
            </Button>
            <Button
              onClick={() => {
                const value = speed === 1 ? 0.75 : 1
                setSpeed(value)
                video.current!.playbackRate = value
              }}
            >
              {speed}×
            </Button>
          </div>
          {moment && (
            <Panel title={moment.metric}>
              <p>{moment.direction}</p>
              <div className="row">
                <Button
                  active={loop}
                  onClick={() => {
                    setLoop(!loop)
                    seek(moment.start)
                    video.current!.play().catch(() => fail(true))
                  }}
                >
                  {loop ? 'Stop replay' : 'Replay segment'}
                </Button>
                <Button onClick={unseen}>{run.unseen.includes(index) ? 'Undo unseen' : 'Mark unseen'}</Button>
              </div>
            </Panel>
          )}
        </div>
        <Panel title="Observations">
          {run.events.map((m, i) => (
            <Button
              key={i}
              active={index === i}
              onClick={() => {
                select(i)
                setLoop(false)
                seek(m.start)
              }}
            >
              {clock(m.start)} · {m.metric} {run.unseen.includes(i) ? '· Unseen' : ''}
            </Button>
          ))}
          {!moment && <p>{run.message || 'No flagged moments.'}</p>}
          <p>Clips delete after seven days.</p>
        </Panel>
      </div>
    </>
  )
}
export default function Runway({ app }: { app: App }) {
  switch (app.route) {
    case 'upload':
      return <SelectVideo app={app} />
    case 'analysis':
      return <Analysis app={app} />
    case 'playback':
      return <Playback app={app} />
    default:
      return <History app={app} />
  }
}
