import { useEffect, useState, useRef } from 'react'
import { Plus, Search, RefreshCw, Camera, Box, Trash2, Upload, ImagePlus, Check, Move } from 'lucide-react'
import type { App } from './app'
import { Button, Heading, Panel, Empty, Progress } from './ui'
import {
  categories,
  defaults,
  eligible,
  filter,
  joints,
  missing,
  supported,
  type Garment,
  type Look,
} from './domain'
import { samples } from './demo'

export function Tile({
  g,
  choose,
  selected = false,
}: {
  g: Garment
  choose: () => void
  selected?: boolean
}) {
  return (
    <button className="tile" aria-pressed={selected} onClick={choose}>
      <div className="photo">
        {g.photo ? <img loading="lazy" src={g.photo} alt="" /> : <span>Photo unavailable</span>}
      </div>
      <strong>{g.name}</strong>
      <small>
        {g.category}
        {!g.verified && ' · Needs anchors'}
      </small>
    </button>
  )
}
export function Filters({ app }: { app: App }) {
  return (
    <div className="row">
      <label className="search">
        <Search />
        <input
          aria-label="Search garments"
          placeholder="Search wardrobe"
          value={app.query}
          onChange={(e) => app.setQuery(e.target.value)}
        />
      </label>
      {['All', ...categories, 'Needs anchors'].map((c) => (
        <Button key={c} active={app.category === c} onClick={() => app.setCategory(c)}>
          {c}
        </Button>
      ))}
    </div>
  )
}
function Catalogue({ app }: { app: App }) {
  const { data, query, category, go, sim } = app
  const list = sim === 'Empty wardrobe' || sim === 'No matches' ? [] : filter(data.garments, query, category)
  const add = () => {
    app.setFile(undefined)
    go('import')
  }
  const refresh = () =>
    app.task(
      () => app.library!.load(),
      (items) => {
        app.setQuery('')
        app.setCategory('All')
        app.move(['wardrobe'])
        app.setStatus('Wardrobe refreshed')
        app.setData(items)
      },
    )
  const selected = list.find((g) => g.id === app.item?.id) ?? list.find((g) => !g.verified) ?? list[0]
  const empty = !data.garments.length || sim === 'Empty wardrobe'
  if (sim === 'Extraction failed')
    return (
      <Empty title="Garment extraction failed">
        <p>Try a plain contrasting surface with even light.</p>
        <Button onClick={add}>Retake photo</Button>
      </Empty>
    )
  if (sim === 'Needs anchors')
    return (
      <Empty title="Preview unavailable">
        <p>Confirm all six anchor points before previewing.</p>
        <Button onClick={() => go('anchors')}>Verify anchors</Button>
      </Empty>
    )
  return (
    <>
      <Heading
        title="Wardrobe"
        meta={
          data.garments.length +
          ' pieces · ' +
          data.garments.filter((g) => !g.verified).length +
          ' need anchors'
        }
      >
        <div className="tabs">
          <Button active>Clothes</Button>
          <Button onClick={() => go('looks')}>Looks</Button>
        </div>
        <Button primary onClick={add}>
          <Plus />
          Add garment
        </Button>
        <Button onClick={refresh}>
          <RefreshCw />
          Refresh
        </Button>
      </Heading>
      <Filters app={app} />
      {sim === 'Loading wardrobe' || app.busy ? (
        <div className="grid-list" role="status">
          {Array.from({ length: 8 }, (_, i) => (
            <div className="skeleton" key={i} />
          ))}
        </div>
      ) : list.length ? (
        <div className="catalogue">
          <div className="grid-list">
            {list.map((g) => (
              <Tile
                key={g.id}
                g={g}
                selected={selected === g}
                choose={() => {
                  app.setItem(g)
                  go('detail')
                }}
              />
            ))}
          </div>
          <aside className="inspector-panel">
            <Panel title="Garment inspector">
              <div className="photo">
                <img src={selected.photo} alt="" />
              </div>
              <h2>{selected.name}</h2>
              <small>
                {selected.category} · {selected.verified ? 'Verified' : 'Needs anchors'}
              </small>
              <Button
                primary
                onClick={() => {
                  app.setItem(selected)
                  go('detail')
                }}
              >
                Open detail
              </Button>
              <Button
                onClick={() => {
                  app.setItem(selected)
                  go('edit')
                }}
              >
                Edit garment
              </Button>
            </Panel>
          </aside>
        </div>
      ) : (
        <Empty title={empty ? 'Your wardrobe is empty' : 'No matching pieces'}>
          <Button
            onClick={
              empty
                ? add
                : () => {
                    app.setQuery('')
                    app.setCategory('All')
                    app.move(['wardrobe'])
                  }
            }
          >
            {empty ? 'Add first garment' : 'Clear filters'}
          </Button>
        </Empty>
      )}
    </>
  )
}
function Photo({ app, g }: { app: App; g: Garment }) {
  const [src, set] = useState(g.photo)
  const [light, change] = useState('Neutral')
  useEffect(() => set(g.photo), [g.photo])
  return (
    <div className="stack">
      <div className={'preview ' + light}>
        {src ? <img src={src} alt={g.name} /> : <Empty title="Photo unavailable" />}
      </div>
      <div className="row">
        <Button onClick={() => app.task(() => app.library!.original(g), set)}>Original</Button>
        <Button onClick={() => set(g.photo)}>Cutout</Button>
        {['Light', 'Neutral', 'Dark'].map((s) => (
          <Button key={s} active={light === s} onClick={() => change(s)}>
            {s}
          </Button>
        ))}
      </div>
    </div>
  )
}
function Detail({ app, g }: { app: App; g: Garment }) {
  return (
    <>
      <Heading title="Garment detail" back={app.back} />
      <div className="split">
        <Photo app={app} g={g} />
        <div className="stack">
          <h2>{g.name}</h2>
          <small>
            {g.category} · {g.verified ? 'Verified anchors' : 'Unverified anchors'}
          </small>
          <div className="row">
            <Button primary disabled={!eligible(g)} onClick={() => app.go('permission')}>
              <Camera />
              Preview
            </Button>
            <Button
              onClick={() => {
                app.setTemplate(
                  g.category === 'Bottoms'
                    ? 'Trousers'
                    : g.category === 'Dresses'
                      ? 'Dress'
                      : g.category === 'Outerwear'
                        ? 'Blazer'
                        : 'Shirt',
                )
                app.setAlignment({ x: 0, y: 0, scale: 1 })
                app.go('setup')
              }}
            >
              <Box />
              View in 3D
            </Button>
          </div>
          {!eligible(g) && (
            <p>
              {['Tops', 'Outerwear'].includes(g.category)
                ? 'Verify the six anchor points to preview this piece.'
                : 'Mirror supports tops and outerwear.'}
            </p>
          )}
          <Panel title="Manage piece">
            <Button onClick={() => app.go('edit')}>Edit garment</Button>
            <Button onClick={() => app.go('anchors')}>Edit anchors</Button>
            <Button
              onClick={() =>
                app.confirm(
                  'Delete garment?',
                  'This removes the photo and marks the piece missing in saved looks.',
                  () => {
                    app.task(
                      () => app.library!.remove(g.id),
                      () =>
                        app.save(
                          { ...app.data, garments: app.data.garments.filter((x) => x.id !== g.id) },
                          () => app.move(['wardrobe']),
                        ),
                    )
                  },
                  'Delete',
                )
              }
            >
              <Trash2 />
              Delete garment
            </Button>
          </Panel>
        </div>
      </div>
    </>
  )
}
export function Drop({ video = false, accept }: { video?: boolean; accept: (f: File) => void }) {
  const input = useRef<HTMLInputElement>(null)
  return (
    <div
      className="drop"
      onDragOver={(e) => e.preventDefault()}
      onDrop={(e) => {
        e.preventDefault()
        const f = e.dataTransfer.files[0]
        if (f) accept(f)
      }}
      onPaste={(e) => {
        const f = e.clipboardData.files[0]
        if (f) accept(f)
      }}
    >
      <Upload size={32} />
      <h2>Drop {video ? 'runway video' : 'garment photograph'} here</h2>
      <small>{video ? 'MP4 or MOV · up to 200 MB' : 'JPEG, PNG or WebP · up to 20 MB'}</small>
      <input
        type="file"
        hidden
        ref={input}
        accept={video ? '.mp4,.mov' : '.jpg,.jpeg,.png,.webp'}
        onChange={(e) => {
          const f = e.target.files?.[0]
          if (f) accept(f)
          e.target.value = ''
        }}
      />
      <Button onClick={() => input.current?.click()}>Browse files</Button>
    </div>
  )
}
export function usePreview(file?: File) {
  const [url, set] = useState('')
  useEffect(() => {
    if (!file) {
      set('')
      return
    }
    const src = URL.createObjectURL(file)
    set(src)
    return () => URL.revokeObjectURL(src)
  }, [file])
  return url
}
async function selectPhoto(file: File) {
  if (!/\.(jpg|jpeg|png|webp)$/i.test(file.name) || file.size > 20 * 1024 * 1024)
    throw Error('Choose a JPEG, PNG or WebP up to 20 MB.')
  const pic = await createImageBitmap(file)
  const valid = pic.width >= 64 && pic.height >= 64 && pic.width * pic.height <= 40000000
  pic.close()
  if (!valid) throw Error('Use a photo between 64 pixels and 40 megapixels.')
  return file
}
function Import({ app }: { app: App }) {
  const url = usePreview(app.file)
  return (
    <>
      <Heading title="Add garment" back={app.back} />
      <div className="split">
        <div className="stack">
          <Drop accept={(f) => app.task(() => selectPhoto(f), app.setFile)} />
          {url && (
            <div className="preview">
              <img src={url} alt="Selected garment" />
            </div>
          )}
        </div>
        <Panel title="Capture mode">
          {['flat', 'worn_upper', 'worn_lower', 'worn_full'].map((m, i) => (
            <Button key={m} active={app.capture === m} onClick={() => app.setCapture(m)}>
              {['Flat-lay', 'Worn upper body', 'Worn lower body', 'Dress'][i]}
            </Button>
          ))}
          <p>Use even light and a plain background. Keep the entire garment in frame.</p>
          {app.demo && (
            <Button
              onClick={() =>
                app.task(
                  async () => new File([await (await fetch('/garments/blazer.webp')).blob()], 'Blazer.webp'),
                  app.setFile,
                )
              }
            >
              Use sample photo
            </Button>
          )}
          <Button primary disabled={!app.file || app.busy} onClick={() => app.go('processing')}>
            Continue
          </Button>
        </Panel>
      </div>
    </>
  )
}
function Processing({ app }: { app: App }) {
  const [started, set] = useState(false)
  function submit() {
    if (!app.file) {
      if (!app.demo) { app.move(['wardrobe', 'import']); return }
      app.setItem({ ...samples().garments[1], id: crypto.randomUUID() })
      app.move(['wardrobe', 'review'])
      return
    }
    set(true)
    app.task(
      () => app.library!.importFile(app.file!, app.capture),
      (g) => {
        app.setItem(g)
        app.setStatus(app.library!.note ? 'Saved without processing: ' + app.library!.note : '')
        app.move(['wardrobe', 'review'])
      },
    )
  }
  useEffect(() => {
    if (!app.demo) submit()
  }, [])
  return app.error ? (
    <Empty title="Import failed">
      <Button onClick={submit}>Retry</Button>
      <Button onClick={app.back}>Retake photo</Button>
    </Empty>
  ) : (
    <Progress
      title="Preparing garment"
      simulate={app.demo && !started}
      steps={
        app.demo
          ? ['Background removal', 'Category detection', 'Anchor detection']
          : app.library?.mode === 'Local'
            ? app.engine?.ready
              ? ['Background removal', 'Category detection', 'Anchor detection']
              : ['Read original photo', 'Prepare manual review']
            : ['Uploading photo', 'Waiting for result']
      }
      cancel={() => app.move(['wardrobe', 'import'])}
      finish={submit}
    />
  )
}
function Edit({ app, g }: { app: App; g: Garment }) {
  const review = app.route === 'review'
  const [draft, set] = useState(g)
  const replacement = app.replacement
  const url = usePreview(replacement)
  function change(next: Garment) {
    set(next)
    app.setDirty(true)
  }
  function save() {
    if (!draft.name.trim()) return
    app.task(
      async () => {
        const item = replacement ? await app.library!.replace(draft, replacement) : draft
        await app.library!.update(item)
        return item
      },
      (item) =>
        app.save(
          { ...app.data, garments: [item, ...app.data.garments.filter((x) => x.id !== item.id)] },
          () => {
            app.setItem(item)
            app.setFile(undefined)
            app.move(['wardrobe', 'detail'])
            app.setStatus('Garment saved')
          },
        ),
    )
  }
  return (
    <>
      <Heading title={review ? 'Import review' : 'Edit garment'} back={app.back} />
      <div className="split">
        <div className="stack">
          <Photo app={app} g={{ ...draft, photo: url || draft.photo }} />
          {app.library?.mode !== 'Hosted' ? (
            <label className="file">
              <ImagePlus />
              Replace photo
              <input
                type="file"
                accept=".jpg,.jpeg,.png,.webp"
                onChange={(e) => {
                  const f = e.target.files?.[0]
                  if (f)
                    app.task(
                      () => selectPhoto(f),
                      (file) => {
                        app.setReplacement(file)
                        change({ ...draft, points: defaults(), verified: false })
                      },
                    )
                }}
              />
            </label>
          ) : (
            <p>Hosted replacement requires importing a new garment.</p>
          )}
        </div>
        <Panel title="Garment information">
          <label>
            Garment name
            <input value={draft.name} onChange={(e) => change({ ...draft, name: e.target.value })} />
          </label>
          <small>{review ? 'Suggested category' : 'Category'}</small>
          <div className="row">
            {categories
              .filter((c) => c !== 'Shoes' || app.library?.mode !== 'Hosted')
              .map((c) => (
                <Button
                  key={c}
                  active={draft.category === c}
                  onClick={() => change({ ...draft, category: c })}
                >
                  {c}
                </Button>
              ))}
          </div>
          <Button
            onClick={() => {
              app.setItem({ ...draft, photo: url || draft.photo })
              app.move(['wardrobe', app.route, 'anchors'])
            }}
          >
            Edit anchors · {draft.verified ? 'Verified' : 'Needs verification'}
          </Button>
          <Button disabled={!draft.name.trim() || app.busy} primary onClick={save}>
            <Check />
            {review ? 'Save to wardrobe' : 'Save changes'}
          </Button>
        </Panel>
      </div>
    </>
  )
}
function Anchors({ app, g }: { app: App; g: Garment }) {
  const [points, set] = useState(g.points)
  const [selected, select] = useState(0)
  function update(i: number, x: number, y: number) {
    set(
      points.map((p, n) =>
        n === i ? { x: Math.min(1, Math.max(0, x)), y: Math.min(1, Math.max(0, y)) } : p,
      ),
    )
    app.setDirty(true)
  }
  function save() {
    const item = { ...g, points, verified: true }
    app.setItem(item)
    if (app.parent === 'review' || app.parent === 'edit') {
      app.move(['wardrobe', app.parent])
      app.setDirty(true)
      return
    }
    app.task(
      () => app.library!.update(item),
      () =>
        app.save({ ...app.data, garments: app.data.garments.map((x) => (x.id === item.id ? item : x)) }, () =>
          app.move(['wardrobe', 'detail']),
        ),
    )
  }
  return (
    <>
      <Heading title="Anchor editor" meta={g.name} back={app.back}>
        <Button onClick={() => { set(defaults()); app.setDirty(true) }}>Reset</Button>
        <Button primary onClick={save}>
          Save anchors
        </Button>
      </Heading>
      <div className="split">
        <div className="anchor-area">
          <div className="anchor-photo">
            <img src={g.photo} alt={g.name} draggable={false} />
            {points.map((p, i) => (
              <button
                key={i}
                aria-label={joints[i]}
                aria-pressed={selected === i}
                className="marker"
                style={{ left: p.x * 100 + '%', top: p.y * 100 + '%' }}
                onPointerDown={(e) => {
                  select(i)
                  e.currentTarget.setPointerCapture(e.pointerId)
                }}
                onPointerMove={(e) => {
                  if (!e.currentTarget.hasPointerCapture(e.pointerId)) return
                  const box = e.currentTarget.parentElement!.getBoundingClientRect()
                  update(i, (e.clientX - box.left) / box.width, (e.clientY - box.top) / box.height)
                }}
                onKeyDown={(e) => {
                  const dx = Number(e.key === 'ArrowRight') - Number(e.key === 'ArrowLeft'),
                    dy = Number(e.key === 'ArrowDown') - Number(e.key === 'ArrowUp')
                  if (dx || dy) {
                    e.preventDefault()
                    update(i, p.x + dx * 0.01, p.y + dy * 0.01)
                  }
                }}
              >
                {i + 1}
              </button>
            ))}
          </div>
        </div>
        <Panel title="Anchor points">
          <p>Drag points or use arrow keys to align shoulders, waist and hem.</p>
          {points.map((p, i) => (
            <Button key={i} active={i === selected} onClick={() => select(i)}>
              <Move />
              {joints[i]} · {Math.round(p.x * 100)}%, {Math.round(p.y * 100)}%
            </Button>
          ))}
        </Panel>
      </div>
    </>
  )
}
function Looks({ app }: { app: App }) {
  const { data } = app
  const [current, set] = useState(data.looks[0])
  const find = (id: string) => data.garments.find((g) => g.id === id)
  const repair = app.route === 'repair'
  const [items, change] = useState(app.look?.items ?? [])
  const look = repair ? app.look! : current
  const rows = repair ? items : look?.items
  function save() {
    const next = { ...look, items }
    app.task(
      () => app.library!.repair(next),
      () =>
        app.save({ ...data, looks: data.looks.map((l) => (l.id === look.id ? next : l)) }, () =>
          app.move(['wardrobe', 'looks']),
        ),
    )
  }
  return (
    <>
      <Heading title={repair ? look.name : 'Saved looks'} back={app.back} />
      {!look ? (
        <Empty title="No saved looks" />
      ) : (
        <div className="split">
          {!repair && (
            <div className="stack">
              {data.looks.map((l) => (
                <Button key={l.id} active={current.id === l.id} onClick={() => set(l)}>
                  {l.name} · {l.items.length} pieces {missing(l, data.garments).length ? '· Needs fix' : ''}
                </Button>
              ))}
            </div>
          )}
          <Panel title={look.name}>
            {rows.map((p, i) => {
              const g = find(p.garment_id)
              return (
                <div key={p.garment_id} className="piece">
                  {g && <img src={g.photo} alt="" />}
                  <div>
                    <strong>{g?.name || 'Missing garment'}</strong>
                    <small>
                      {p.slot}
                      {p.pinned ? ' · Pinned' : ''}
                    </small>
                  </div>
                  {!g && repair && (
                    <>
                      <select
                        aria-label={'Replace ' + p.slot}
                        value=""
                        onChange={(e) => {
                          change(items.map((x) => (x === p ? { ...p, garment_id: e.target.value } : x)))
                          app.setDirty(true)
                        }}
                      >
                        <option value="" disabled>
                          Replace piece
                        </option>
                        {data.garments
                          .filter((g) => !items.some((x) => x.garment_id === g.id))
                          .map((g) => (
                            <option key={g.id} value={g.id}>
                              {g.name}
                            </option>
                          ))}
                      </select>
                      <Button
                        onClick={() => {
                          change(items.filter((x) => x !== p))
                          app.setDirty(true)
                        }}
                      >
                        Remove
                      </Button>
                    </>
                  )}
                </div>
              )
            })}
            {repair ? (
              <div className="row">
                <Button
                  onClick={() => {
                    change(items.filter((p) => find(p.garment_id)))
                    app.setDirty(true)
                  }}
                >
                  Remove all missing items
                </Button>
                <Button primary disabled={items.some((p) => !find(p.garment_id))} onClick={save}>
                  Save repair
                </Button>
              </div>
            ) : (
              missing(look, data.garments).length > 0 && (
                <Button
                  primary
                  onClick={() => {
                    app.setLook(look)
                    app.go('repair')
                  }}
                >
                  Resolve entire outfit
                </Button>
              )
            )}
          </Panel>
        </div>
      )}
    </>
  )
}
export function Wardrobe({ app }: { app: App }) {
  const g = app.item!
  switch (app.route) {
    case 'detail':
      return <Detail app={app} g={g} />
    case 'edit':
    case 'review':
      return <Edit app={app} g={g} />
    case 'anchors':
      return <Anchors app={app} g={g} />
    case 'import':
      return <Import app={app} />
    case 'processing':
      return <Processing app={app} />
    case 'looks':
    case 'repair':
      return <Looks app={app} />
    default:
      return <Catalogue app={app} />
  }
}
