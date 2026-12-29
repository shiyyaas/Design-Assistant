import { useEffect, useState, type ReactNode } from 'react'
import { isTauri } from '@tauri-apps/api/core'
import { getCurrentWindow } from '@tauri-apps/api/window'
import {
  Camera,
  Footprints,
  Menu,
  Minus,
  Square,
  Copy,
  Shirt,
  Settings,
  X,
  PanelsTopLeft,
} from 'lucide-react'
import { title, type Route } from './frames'
import { Button } from './ui'

export function Shell({
  route,
  mode,
  go,
  inspect,
  children,
}: {
  route: Route
  mode: string
  go: (r: Route) => void
  inspect: () => void
  children: ReactNode
}) {
  const [collapsed, set] = useState(false)
  const [maximized, max] = useState(false)
  const native = isTauri() ? getCurrentWindow() : null
  const setup = ['choose', 'local', 'download', 'hosted'].includes(route)
  const active = ['mirror', 'permission', 'calibration', 'live', 'mirrorStates'].includes(route)
    ? 'mirror'
    : ['runway', 'playback', 'analysis', 'upload', 'runwayStates'].includes(route)
      ? 'runway'
      : ['settings', 'mode', 'generalStates'].includes(route)
        ? 'settings'
        : 'wardrobe'
  useEffect(() => {
    if (!native) return
    const update = () => native.isMaximized().then(max)
    update()
    const unlisten = native.onResized(update)
    return () => {
      unlisten.then((fn) => fn())
    }
  }, [])
  const links = [
    ['wardrobe', 'Wardrobe', Shirt],
    ['mirror', 'Mirror', Camera],
    ['runway', 'Runway', Footprints],
    ['settings', 'Settings', Settings],
  ] as const
  function link([key, name, Icon]: (typeof links)[number], i: number) {
    return (
      <button
        key={key}
        aria-label={name}
        title={name + ' · Ctrl+' + (i + 1)}
        aria-current={active === key ? 'page' : undefined}
        onClick={() => go(key)}
      >
        <Icon />
        <span>{name}</span>
        <small>{i + 1}</small>
      </button>
    )
  }
  return (
    <div className={'shell ' + (collapsed ? 'compact' : '') + (setup ? ' setup' : '')}>
      <header data-tauri-drag-region>
        {!setup && (
          <button aria-label="Toggle sidebar" onClick={() => set(!collapsed)}>
            <Menu />
          </button>
        )}
        <small data-tauri-drag-region>{title(route)}</small>
        <div className="drag" data-tauri-drag-region />
        {mode === 'Demo' && (
          <span className="demo-badge" role="status">
            Demo Mode
          </span>
        )}
        {mode === 'Demo' && (
          <Button onClick={inspect}>
            <PanelsTopLeft />
            Demo · Inspector
          </Button>
        )}
        {native && (
          <div className="window">
            <button title="Minimize" aria-label="Minimize" onClick={() => native.minimize()}>
              <Minus />
            </button>
            <button
              title="Maximize or restore"
              aria-label="Maximize or restore"
              onClick={() => native.toggleMaximize()}
            >
              {maximized ? <Copy /> : <Square />}
            </button>
            <button title="Close" aria-label="Close" onClick={() => native.close()}>
              <X />
            </button>
          </div>
        )}
      </header>
      {!setup && (
        <aside className="sidebar">
          <nav aria-label="Main navigation">{links.slice(0, 3).map(link)}</nav>
          <div>
            <small>{mode}</small>
            {link(links[3], 3)}
          </div>
        </aside>
      )}
      <main key={['permission', 'calibration', 'live'].includes(route) ? 'camera' : route}>{children}</main>
      {native &&
        !maximized &&
        ['North', 'South', 'East', 'West', 'NorthEast', 'NorthWest', 'SouthEast', 'SouthWest'].map((edge) => (
          <div
            key={edge}
            className={'edge ' + edge}
            onMouseDown={() =>
              native.startResizeDragging(edge as Parameters<typeof native.startResizeDragging>[0])
            }
          />
        ))}
    </div>
  )
}
