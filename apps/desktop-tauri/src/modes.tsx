import { useState } from 'react'
import { Monitor, Server, Eye } from 'lucide-react'
import type { App } from './app'
import { Button, Heading, Panel, Progress, Dialog } from './ui'
import { reviewBuild } from './frames'
import { address, connect } from './repository'

function Hosted({ app }: { app: App }) {
  const [url, setUrl] = useState(app.library?.url || '')
  const [token, setToken] = useState('')
  const [visible, show] = useState(false)
  const [verified, setVerified] = useState(false)
  function test(save = false) {
    app.task(
      async () => {
        const value = address(url)
        if (app.demo && app.preview) {
          if (app.sim === 'Connection failed') throw Error('Simulated connection failure')
          return value
        }
        return connect(value, token, save)
      },
      (value) => {
        if (!save) setVerified(true)
        else if (app.demo && app.preview) app.move(['wardrobe'])
        else app.activate('Hosted', value)
      },
    )
  }
  return (
    <>
      <Heading title="Connect to Hosted server" back={app.back} />
      <div className="split">
        <Panel title="Server configuration">
          <label>
            Server URL
            <input
              disabled={app.busy}
              type="url"
              value={url}
              placeholder="https://studio.example"
              onChange={(e) => {
                setVerified(false)
                setUrl(e.target.value)
              }}
            />
          </label>
          <label>
            Access token · Optional
            <div className="row">
              <input
                type={visible ? 'text' : 'password'}
                disabled={app.busy}
                autoComplete="off"
                value={token}
                onChange={(e) => {
                  setToken(e.target.value)
                  setVerified(false)
                }}
              />
              <Button aria-label="Show or hide token" onClick={() => show(!visible)}>
                <Eye />
              </Button>
            </div>
          </label>
          <div className="row">
            <Button disabled={app.busy} onClick={() => test()}>
              Test connection
            </Button>
            <Button primary disabled={!verified || app.busy} onClick={() => test(true)}>
              Connect and continue
            </Button>
          </div>
        </Panel>
        <Panel title="Verification results">
          {app.demo && app.preview && <small>Simulation · no requests sent</small>}
          {verified ? (
            <>
              <h2>Reachable</h2>
              <p>Authentication verified</p>
              <p>Wardrobe and Looks compatible</p>
            </>
          ) : (
            <p>Enter your server address and test the connection.</p>
          )}
          <Button onClick={() => app.go('local')}>Use Local</Button>
        </Panel>
      </div>
    </>
  )
}
function Choose({ app }: { app: App }) {
  const [local, set] = useState(true)
  return (
    <div className="center">
      <small>Step 1 of 3 · No account required</small>
      <Heading title="Choose operating mode" back={app.library ? app.back : undefined} />
      <div className="split">
        {[true, false].map((option) => (
          <button
            key={String(option)}
            className="mode-card"
            aria-pressed={option === local}
            onClick={() => set(option)}
          >
            <div className="row">
              {option ? <Monitor /> : <Server />}
              <h2>{option ? 'Local' : 'Hosted'}</h2>
              <small>{option === local ? 'Selected' : 'Select'}</small>
            </div>
            <p>
              {option
                ? 'Keep your wardrobe and clips on this computer. Manual features work offline.'
                : 'Connect to a compatible server for cutouts and runway analysis.'}
            </p>
            <div className="split">
              <div>
                <small>Privacy</small>
                <strong>{option ? 'Stays on PC' : 'Your server'}</strong>
              </div>
              <div>
                <small>Internet</small>
                <strong>{option ? 'Setup only' : 'Required'}</strong>
              </div>
              <div>
                <small>Storage</small>
                <strong>{option ? 'Local disk' : 'Remote server'}</strong>
              </div>
              <div>
                <small>Processing</small>
                <strong>{option ? 'Manual' : 'Server'}</strong>
              </div>
            </div>
          </button>
        ))}
      </div>
      <div className="row">
        <Button primary onClick={() => app.go(local ? 'local' : 'hosted')}>
          Continue with {local ? 'Local' : 'Hosted'}
        </Button>
        {!app.demo && <Button onClick={app.enterDemo}>Open Demo Mode</Button>}
      </div>
      <small>Collections stay separate when switching modes.</small>
    </div>
  )
}
function Local({ app }: { app: App }) {
  return (
    <>
      <Heading title="Local setup" meta="Step 2 of 3" back={app.back} />
      <div className="split">
        <Panel title="System readiness">
          <h2>Manual wardrobe · Ready</h2>
          <p>Private storage and clip playback available offline.</p>
          <p>
            Automatic processing requires the future bundled worker. No separate software setup is required
            for manual use.
          </p>
          <Button primary onClick={() => (app.preview ? app.move(['wardrobe']) : app.activate('Local'))}>
            Continue to wardrobe
          </Button>
        </Panel>
        <Panel title="AI model packs">
          {['Wardrobe cutout & anchors', 'Mirror pose & overlay', 'Runway walk analysis'].map((name, i) => (
            <div className="piece" key={i}>
              <strong>{name}</strong>
              <small>
                {i ? 'Optional' : 'Required'} · {[220, 240, 180][i]} MB · Not installed
              </small>
            </div>
          ))}
          {app.demo && <Button onClick={() => app.go('download')}>Simulate model setup</Button>}
        </Panel>
      </div>
    </>
  )
}
function Settings({ app }: { app: App }) {
  const mode = app.library!.mode
  const manage = app.route === 'mode'
  return (
    <>
      <Heading title={manage ? 'Operating mode settings' : 'Settings'} back={app.back} />
      <div className="settings">
        <nav className="stack">
          <Button active={!manage} onClick={() => app.go('settings', true)}>
            Preferences
          </Button>
          <Button active={manage} onClick={() => app.go('mode')}>
            Operating mode
          </Button>
        </nav>
        <div className="stack">
          <Panel title="Active mode">
            <h2>{mode}</h2>
            <p>
              {mode === 'Hosted'
                ? app.library!.url
                : mode === 'Demo'
                  ? 'Isolated samples · simulated processing'
                  : 'Manual wardrobe · offline ready'}
            </p>
            <div className="row">
              <Button onClick={() => app.go('choose')}>Switch mode</Button>
            </div>
          </Panel>
          {app.demo ? (
            <Panel title="Demo Mode">
              <p>
                Sample garments, looks, models and clips are active. Demo data is stored separately and never
                changes your Local or Hosted collections.
              </p>
              <div className="row">
                <Button onClick={app.inspector}>Screen inspector</Button>
                <Button onClick={app.reset}>Reset Demo Data</Button>
                <Button primary onClick={app.exitDemo}>
                  Exit Demo Mode
                </Button>
              </div>
            </Panel>
          ) : (
            <Panel title="Demo Mode">
              <p>
                Explore the sample wardrobe, saved looks, 3D models and runway review without a server or an
                account. Demo data is isolated from your own collection.
              </p>
              <Button onClick={app.enterDemo}>Open Demo Mode</Button>
            </Panel>
          )}
          {manage ? (
            <>
              <Panel title="Local mode">
                <Button onClick={() => app.go('local')}>Manage local models</Button>
              </Panel>
              <Panel title="Hosted server">
                <Button onClick={() => app.go('hosted')}>Test connection / edit server</Button>
              </Panel>
            </>
          ) : (
            <>
              <Panel title="Appearance">
                <div className="row">
                  {['light', 'dark', 'system'].map((theme) => (
                    <Button key={theme} active={theme === app.theme} onClick={() => app.setTheme(theme)}>
                      {theme}
                    </Button>
                  ))}
                </div>
              </Panel>
              <Panel title="Privacy & data">
                <p>Camera frames stay on this device. Runway clips expire after seven days.</p>
              </Panel>
              <Panel title="Storage">
                <p>
                  {app.data.garments.length} garments · {app.data.looks.length} looks · {app.data.runs.length}{' '}
                  clips
                </p>
                <div className="row">
                  {(['garments', 'runs'] as const).map((key) => (
                    <Button
                      key={key}
                      disabled={!app.data[key].length}
                      onClick={() =>
                        app.confirm(
                          'Delete all ' + key + '?',
                          'Remove these records from the active collection?',
                          () => {
                            app.task(
                              async () => {
                                for (const g of app.data[key]) await app.library!.remove(g.id, key === 'runs')
                              },
                              () => app.save({ ...app.data, [key]: [] }, () => app.setStatus('Removed')),
                            )
                          },
                          'Delete all',
                        )
                      }
                    >
                      Delete all {key}
                    </Button>
                  ))}
                </div>
              </Panel>
              <Panel title="About & licenses">
                <small>Fashyy {import.meta.env.VITE_APP_VERSION || '0.1.0'}{reviewBuild && ' · Review'}</small>
                <div className="row">
                  {['inter', 'jetbrains'].map((name) => (
                    <Button
                      key={name}
                      onClick={() =>
                        app.task(
                          async () => await (await fetch('/fonts/' + name + '_license.txt')).text(),
                          (text) =>
                            app.setDialog(
                              <Dialog title={name + ' license'} close={() => app.setDialog(undefined)}>
                                <p className="whitespace-pre-wrap">{text}</p>
                              </Dialog>,
                            ),
                        )
                      }
                    >
                      {name} license
                    </Button>
                  ))}
                </div>
              </Panel>
            </>
          )}
        </div>
      </div>
    </>
  )
}
export function Modes({ app }: { app: App }) {
  switch (app.route) {
    case 'choose':
      return <Choose app={app} />
    case 'local':
      return <Local app={app} />
    case 'download':
      return (
        <Progress
          title="Setting up Local mode"
          steps={[
            'Prepare local backend',
            'Download required models',
            'Verify model files',
            'Check readiness',
          ]}
          cancel={app.back}
          finish={() => {
            app.move(['wardrobe'])
            app.setStatus('Simulated setup complete')
          }}
        />
      )
    case 'hosted':
      return <Hosted app={app} />
    default:
      return <Settings app={app} />
  }
}
