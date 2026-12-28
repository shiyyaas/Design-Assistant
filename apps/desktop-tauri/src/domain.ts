export const categories = ['Tops', 'Bottoms', 'Outerwear', 'Dresses', 'Shoes', 'Other', 'Uncategorized']
export const joints = [
  'Left shoulder',
  'Right shoulder',
  'Left waist',
  'Right waist',
  'Left hem',
  'Right hem',
]
export const keys = ['shoulder_left', 'shoulder_right', 'waist_left', 'waist_right', 'hem_left', 'hem_right']
export type Point = { x: number; y: number }
export const defaults = (): Point[] =>
  [0.22, 0.52, 0.88].flatMap((y) => [
    { x: 0.3, y },
    { x: 0.7, y },
  ])
export type Garment = {
  id: string
  name: string
  category: string
  verified: boolean
  points: Point[]
  photo: string
  original?: string
  added?: number
}
export type Piece = { garment_id: string; slot: string; pinned: boolean; position?: Record<string, number> }
export type Look = { id: string; name: string; items: Piece[] }
export type Moment = { metric: string; start: number; end: number; direction: string }
export type Run = {
  id: string
  name: string
  created: number
  video: string
  events: Moment[]
  message?: string
  unseen: number[]
  sample?: boolean
}
export type Collection = { garments: Garment[]; looks: Look[]; runs: Run[] }
export type Mode = 'Local' | 'Demo' | 'Hosted'
export const eligible = (g: Garment) => g.verified && ['Tops', 'Outerwear'].includes(g.category)
export const supported = (g: Garment) => ['Tops', 'Outerwear', 'Bottoms', 'Dresses'].includes(g.category)
export const clock = (n: number) =>
  [Math.floor(n / 60), Math.floor(n % 60)].map((v) => String(v).padStart(2, '0')).join(':')
export const week = 604800000
export function filter(items: Garment[], query: string, category: string) {
  return items.filter(
    (g) =>
      (category === 'All' || g.category === category || (category === 'Needs anchors' && !g.verified)) &&
      (g.name + ' ' + g.category).toLowerCase().includes(query.trim().toLowerCase()),
  )
}
export function missing(look: Look, items: Garment[]) {
  return look.items.filter((p) => !items.some((g) => g.id === p.garment_id))
}
export interface Repository {
  load(): Promise<Collection>
  save(value: Collection): Promise<void>
  importFile(file: File, mode: string): Promise<Garment>
  update(item: Garment): Promise<void>
  remove(id: string, video?: boolean): Promise<void>
  repair(look: Look): Promise<void>
  analyze(file: File): Promise<Run>
}
