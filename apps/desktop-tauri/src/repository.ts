import { invoke, isTauri } from '@tauri-apps/api/core'
import {
  defaults,
  keys,
  week,
  type Collection,
  type Garment,
  type Look,
  type Mode,
  type Moment,
  type Repository,
  type Run,
} from './domain'
import { samples } from './demo'
import { profile } from './frames'
import { analyse, discardGarment, engine, original as originalBytes, process, texture } from './local'

type ServerGarment = {
  id: string
  category: string
  anchors: Record<string, { x: number; y: number }>
  anchors_verified: boolean
}
type Storage = { collection: Collection; files: Record<string, Blob>; originals?: Record<string, Blob> }
const empty = (): Collection => ({ garments: [], looks: [], runs: [] })
const record = <T>(action: string, key = '', payload?: unknown) =>
  invoke<T>('record', { action, key, payload })
export const connect = (url: string, token: string, save: boolean) =>
  invoke<string>('connect', { url, token, save })
export function address(value: string) {
  const url = new URL(value.trim())
  if (url.protocol !== 'https:' || url.username || url.password || url.search || url.hash || url.port === '0')
    throw Error('Enter a valid HTTPS server URL.')
  return url.href
}

async function storage(database: string, key: string, value?: Storage): Promise<Storage | undefined> {
  const db = await new Promise<IDBDatabase>((resolve, reject) => {
    const req = indexedDB.open(database, 1)
    req.onupgradeneeded = () => req.result.createObjectStore('collections')
    req.onsuccess = () => resolve(req.result)
    req.onerror = () => reject(req.error)
  })
  return new Promise((resolve, reject) => {
    const tx = db.transaction('collections', value ? 'readwrite' : 'readonly')
    const store = tx.objectStore('collections')
    const req = value ? store.put(value, key) : store.get(key)
    tx.oncomplete = () => {
      db.close()
      resolve(value ?? req.result)
    }
    tx.onabort = () => {
      db.close()
      reject(tx.error)
    }
  })
}

export class Library implements Repository {
  private files: Record<string, Blob> = {}
  private originals: Record<string, Blob> = {}
  private urls = new Set<string>()
  private names = new Map<string, string>()
  private key: string
  private database: string
  note = ''
  constructor(
    readonly mode: Mode,
    readonly url = '',
  ) {
    this.key = mode + ':' + url
    this.database = mode === 'Demo' ? 'fashyy-demo' : 'fashyy-' + profile
  }
  private blob(file: Blob) {
    const url = URL.createObjectURL(file)
    this.urls.add(url)
    return url
  }
  dispose() {
    this.urls.forEach((url) => URL.revokeObjectURL(url))
    this.urls.clear()
  }
  private store(id: string, blob: Blob) {
    this.files[id] = blob
    return this.blob(blob)
  }
  private async media(key: string, kind: string) {
    const bytes = await invoke<ArrayBuffer>('media', { key, kind })
    return this.blob(new Blob([bytes], { type: kind === 'video' ? 'video/mp4' : 'image/png' }))
  }
  private async garment(g: ServerGarment): Promise<Garment> {
    const category = g.category[0].toUpperCase() + g.category.slice(1)
    const points = keys.map((key, i) => g.anchors?.[key] ?? defaults()[i])
    const photo = await this.media(g.id, 'texture').catch(() => '')
    return {
      id: g.id,
      name: this.names.get(g.id) ?? category,
      category,
      points,
      photo,
      verified: g.anchors_verified,
    }
  }
  async load(): Promise<Collection> {
    this.dispose()
    const saved = await storage(this.database, this.key)
    const data = saved?.collection ?? (this.mode === 'Demo' ? samples() : empty())
    this.files = saved?.files ?? {}
    this.originals = saved?.originals ?? {}
    this.names = new Map(data.garments.map((g) => [g.id, g.name]))
    if (this.mode === 'Hosted') {
      await invoke('resume', { url: this.url })
      const [items, looks] = await Promise.all([record<ServerGarment[]>('garments'), record<Look[]>('looks')])
      data.garments = []
      for (let i = 0; i < items.length; i += 6)
        data.garments.push(...(await Promise.all(items.slice(i, i + 6).map((g) => this.garment(g)))))
      data.looks = looks
    } else if (isTauri()) await invoke('disconnect')
    data.runs = data.runs.filter((r) => Date.now() - r.created < week)
    data.garments.forEach((g) => {
      if (this.files[g.id]) g.photo = this.blob(this.files[g.id])
      if (this.originals[g.id]) g.original = this.blob(this.originals[g.id])
    })
    data.runs.forEach((r) => {
      if (this.files[r.id]) r.video = this.blob(this.files[r.id])
    })
    await this.save(data)
    return data
  }
  async save(data: Collection) {
    const ids = new Set([...data.garments, ...data.runs].map((g) => g.id))
    const files = Object.fromEntries(Object.entries(this.files).filter(([id]) => ids.has(id)))
    this.originals = Object.fromEntries(Object.entries(this.originals).filter(([id]) => ids.has(id)))
    const collection = {
      ...data,
      garments: data.garments.map((g) => ({
        ...g,
        photo: g.photo.startsWith('blob:') ? '' : g.photo,
        original: undefined,
      })),
      runs: data.runs.map((r) => ({ ...r, video: r.video.startsWith('blob:') ? '' : r.video })),
    }
    await storage(this.database, this.key, { collection, files })
    this.files = files
  }
  async reset() {
    if (this.mode !== 'Demo') throw Error('Demo only')
    this.files = {}
    this.originals = {}
    const data = samples()
    await this.save(data)
    return data
  }
  async importFile(file: File, mode: string): Promise<Garment> {
    if (this.mode === 'Hosted') {
      const result = await invoke<{ garment: ServerGarment; suggested_category?: string }>(
        'upload',
        await file.arrayBuffer(),
        { headers: { 'x-mode': mode } },
      )
      const g = await this.garment(result.garment)
      if (result.suggested_category)
        g.category = result.suggested_category.replace(/^./, (s) => s.toUpperCase())
      return g
    }
    const id = crypto.randomUUID()
    const name = file.name.replace(/\.[^.]+$/, '')
    if (await engine()) {
      try {
        const { result, points } = await process(file, mode)
        const cutout = await texture(result.garment.id)
        const source = await originalBytes(result.garment.id).catch(() => file)
        await discardGarment(result.garment.id)
        const category = result.suggested_category ?? result.garment.category
        this.originals[id] = source
        return {
          id,
          name,
          category: category[0].toUpperCase() + category.slice(1),
          points,
          photo: this.store(id, cutout),
          original: this.blob(source),
          verified: result.garment.anchors_verified,
          added: Date.now(),
        }
      } catch (error) {
        this.note = String(error)
      }
    }
    return {
      id,
      name,
      category: 'Uncategorized',
      points: defaults(),
      photo: this.blob(file),
      verified: false,
      added: Date.now(),
    }
  }
  async replace(g: Garment, file: File, mode = 'flat') {
    if (this.mode === 'Hosted') throw Error('Hosted replacement requires a new import.')
    if (await engine()) {
      try {
        const { result, points } = await process(file, mode)
        const cutout = await texture(result.garment.id)
        const source = await originalBytes(result.garment.id).catch(() => file)
        await discardGarment(result.garment.id)
        this.originals[g.id] = source
        return {
          ...g,
          points,
          verified: result.garment.anchors_verified,
          photo: this.store(g.id, cutout),
          original: this.blob(source),
        }
      } catch (error) {
        this.note = String(error)
      }
    }
    return { ...g, photo: this.store(g.id, file), original: undefined }
  }
  async original(g: Garment) {
    if (this.mode === 'Hosted') return this.media(g.id, 'original')
    if (this.originals[g.id]) return this.blob(this.originals[g.id])
    return g.photo
  }
  async update(g: Garment) {
    if (this.mode === 'Hosted')
      await record('edit', g.id, {
        category: g.category.toLowerCase(),
        anchors_verified: g.verified,
        anchors: Object.fromEntries(keys.map((k, i) => [k, g.points[i]])),
      })
    this.names.set(g.id, g.name)
  }
  async repair(look: Look) {
    if (this.mode === 'Hosted') await record('repair', look.id, { items: look.items })
  }
  async remove(id: string, video = false) {
    if (this.mode === 'Hosted') await record(video ? 'deleteRun' : 'delete', id)
  }
  async analyze(file: File): Promise<Run> {
    if (this.mode === 'Hosted') {
      const result = await invoke<{ id: string; events?: Moment[]; message?: string }>(
        'upload',
        await file.arrayBuffer(),
        { headers: { 'x-mode': 'video' } },
      )
      return {
        id: result.id,
        name: file.name,
        created: Date.now(),
        events: result.events ?? [],
        message: result.message,
        video: this.blob(file),
        unseen: [],
      }
    }
    const id = crypto.randomUUID()
    if (await engine()) {
      try {
        const result = await analyse(file)
        return {
          id,
          name: file.name,
          created: Date.now(),
          unseen: [],
          video: this.store(id, file),
          events: result.events ?? [],
          message: result.message,
        }
      } catch (error) {
        this.note = String(error)
      }
    }
    return {
      id,
      name: file.name,
      created: Date.now(),
      unseen: [],
      video: this.store(id, file),
      sample: false,
      events: [],
      message: 'Local playback only. Analysis requires a processing provider.',
    }
  }
  async playback(run: Run): Promise<Run> {
    if (Date.now() - run.created >= week) throw Error('This clip has expired.')
    if (this.mode !== 'Hosted') return run
    const result = await record<{ events?: Moment[]; message?: string }>('run', run.id)
    return { ...run, events: result.events ?? [], message: result.message, video: await this.media(run.id, 'video') }
  }
}
