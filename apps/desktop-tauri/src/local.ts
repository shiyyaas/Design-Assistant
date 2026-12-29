import { invoke, isTauri } from '@tauri-apps/api/core'
import { defaults, keys, type Moment, type Point } from './domain'

export type Engine = { url: string; token: string }
export type ModelFile = { key: string; path: string; ready: boolean; bytes: number; minimum: number }
export type Readiness = {
  ready: boolean
  install: { state: 'idle' | 'running' | 'ready' | 'failed'; key: string | null; error: string | null }
  models: ModelFile[]
  tools: { ffmpeg: boolean; ffprobe: boolean }
}
export type Processed = {
  id: string
  category: string
  anchors: Record<string, Point>
  anchors_verified: boolean
}
type Upload = {
  garment: Processed
  flags: string[]
  suggested_category?: string
  suggested_confidence?: number
}
type Analytics = { id: string; events?: Moment[]; message?: string }

const names: Record<string, string> = {
  cutout: 'Wardrobe cutout',
  cutout_worn: 'Worn-garment cutout',
  category: 'Category suggestion',
  labels: 'Category labels',
  pose: 'Runway pose',
}

export const label = (key: string) => names[key] ?? key

let discovered: Promise<Engine | null> | undefined

async function discover(): Promise<Engine | null> {
  if (isTauri()) return invoke<Engine | null>('local_worker').catch(() => null)
  const url = import.meta.env.VITE_LOCAL_WORKER_URL
  return url ? { url, token: import.meta.env.VITE_LOCAL_WORKER_TOKEN ?? '' } : null
}

export const engine = () => (discovered ??= discover())
export const forget = () => {
  discovered = undefined
}

async function call<T>(path: string, init: RequestInit = {}): Promise<T> {
  const worker = await engine()
  if (!worker) throw Error('Local processing is not running. Use manual entry or Hosted mode.')
  const response = await fetch(worker.url + path, {
    ...init,
    headers: { ...(init.headers ?? {}), Authorization: `Bearer ${worker.token}` },
  })
  if (!response.ok) {
    const body = (await response.json().catch(() => null)) as { error?: { message?: string } } | null
    throw Error(body?.error?.message || `Local processing failed (${response.status}).`)
  }
  if (response.status === 204) return undefined as T
  return response.json() as Promise<T>
}

export const readiness = () => call<Readiness>('/models')
export const install = () => call<Readiness>('/models/install', { method: 'POST' })

export async function process(file: File, mode: string) {
  const form = new FormData()
  form.append('file', file)
  form.append('mode', mode)
  const result = await call<Upload>('/garments', { method: 'POST', body: form })
  const fallback = defaults()
  const points = keys.map((key, index) => result.garment.anchors[key] ?? fallback[index])
  return { result, points }
}

async function bytes(path: string, failure: string) {
  const worker = await engine()
  if (!worker) throw Error('Local processing is not running.')
  const response = await fetch(worker.url + path, { headers: { Authorization: `Bearer ${worker.token}` } })
  if (!response.ok) throw Error(failure)
  return response.blob()
}

export const texture = (id: string) => bytes(`/garments/${id}/texture`, 'The processed cutout could not be read.')
export const original = (id: string) => bytes(`/garments/${id}/original`, 'The original photo could not be read.')

export const discardGarment = (id: string) => call<unknown>(`/garments/${id}`, { method: 'DELETE' }).catch(() => {})

export async function analyse(file: File) {
  const form = new FormData()
  form.append('file', file)
  const result = await call<Analytics>('/runway/analyze', { method: 'POST', body: form })
  await call<unknown>(`/runway/${result.id}`, { method: 'DELETE' }).catch(() => {})
  return result
}
