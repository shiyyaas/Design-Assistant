import { defaults, type Collection, type Run, type Garment } from './domain'

export function sampleRun(name = 'Studio Walk — Morning Take'): Run {
  return {
    id: crypto.randomUUID(),
    name,
    created: Date.now(),
    video: '/fixtures/walk.mp4',
    sample: true,
    unseen: [],
    events: [
      { metric: 'Posture', start: 3, end: 5, direction: 'Vertical alignment steady at entry' },
      { metric: 'Arm movement', start: 8, end: 10, direction: 'Left swing narrows mid-approach' },
      { metric: 'Foot placement', start: 10, end: 12, direction: 'Wide pivot step entering turn' },
      { metric: 'Shoulder rotation', start: 14, end: 16, direction: 'Return angle facing away from lens' },
    ],
  }
}
export function samples(): Collection {
  const garments: Garment[] = [
    ['ivory', 'Ivory Shirt', 'Tops'],
    ['blazer', 'Black Fitted Blazer', 'Outerwear'],
    ['trousers', 'Tailored Trousers', 'Bottoms'],
    ['tee', 'White Tee', 'Tops'],
    ['sweater', 'Tan Sweater', 'Tops'],
    ['loafers', 'Loafers', 'Shoes'],
    ['jeans', 'Dark Jeans', 'Bottoms'],
    ['sage', 'Sage Top', 'Tops'],
    ['dress', 'Black Dress', 'Dresses'],
  ].map(([id, name, category]) => ({
    id,
    name,
    category,
    photo: '/garments/' + id + '.webp',
    verified: id !== 'blazer',
    points: defaults(),
  }))
  const looks = [
    ['Paris Casting', 'ivory', 'trousers', 'missing'],
    ['Show Package', 'tee', 'jeans', 'loafers', 'blazer'],
    ['Agency Drop', 'sage', 'trousers', 'loafers'],
    ['Editorial Test', 'sweater', 'jeans', 'loafers'],
  ].map(([name, ...ids], i) => ({
    id: 'look' + i,
    name,
    items: ids.map((garment_id, n) => ({
      garment_id,
      slot: ['top', 'bottom', 'shoes', 'outerwear'][n],
      pinned: n === 0,
    })),
  }))
  const runs = ['Studio Walk — Morning Take', 'Tailored Blazer Turn', 'Heels Pace Check'].map((name, i) => ({
    ...sampleRun(name),
    created: Date.now() - (i * 2 + 1) * 86400000,
  }))
  return { garments, looks, runs }
}
