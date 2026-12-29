import { test, expect, type Page } from '@playwright/test'
import { frames, boards } from '../src/frames'
const button = (p: Page, name: string | RegExp) =>
  p.getByRole('button', { name, exact: typeof name === 'string' })
async function demo(p: Page) {
  await p.goto('/')
  await p.locator('.splash').waitFor({ state: 'detached' })
  await button(p, 'Open Demo Mode').click()
  await expect(p.locator('.tile').getByText('Ivory Shirt')).toBeVisible()
}
async function inspect(p: Page, name: string) {
  await button(p, /Demo · Inspector/).click()
  await p.getByRole('dialog').getByRole('button', { name, exact: true }).click()
}
test('31 Windows references and all state boards', async ({ page: p }, info) => {
  const errors: string[] = []
  p.on('pageerror', (e) => errors.push(e.message))
  await demo(p)
  expect(new Set(frames.map((f) => f[2])).size).toBe(31)
  for (const [route, name] of frames) {
    await inspect(p, name)
    const processing = ['processing', 'analysis', 'download', 'preparing'].includes(route)
    await expect(p.locator(processing ? 'main h2' : 'main h1').first()).toBeVisible()
    if (route === 'viewer') await expect(p.getByText('Model ready')).toBeVisible()
    if (route === 'live' || route === 'calibration') await expect(p.locator('.feed')).toBeVisible()
    if (route === 'mirror') await expect(p.locator('.tile').first()).toBeVisible()
    if (route === 'runway') await expect(p.locator('.session')).toHaveCount(3)
    await p
      .locator('main img[src]')
      .evaluateAll((images) => Promise.all(images.map((img) => (img as HTMLImageElement).decode())))
    await p.evaluate(() => document.fonts.ready)
    await p.locator('.page').evaluate((el) => Promise.all(el.getAnimations().map((x) => x.finished)))
    await p.screenshot({ path: info.outputPath(route + '.png') })
    if (route in boards)
      for (const state of boards[route as keyof typeof boards]) {
        await inspect(p, name)
        await button(p, state).click()
        await expect(p.getByText('Demo · ' + state, { exact: false })).toBeVisible()
        if (await p.getByRole('dialog').count()) await button(p, 'Close dialog').click()
      }
  }
  expect(errors).toEqual([])
})
test('filters, back, import, edit and isolation', async ({ page: p }) => {
  await demo(p)
  await p.getByLabel('Search garments').fill('ivory')
  await button(p, 'Tops').click()
  await expect(p.locator('.tile')).toHaveCount(1)
  await button(p, /Ivory Shirt/).click()
  await button(p, 'Back').click()
  await expect(p.getByLabel('Search garments')).toHaveValue('ivory')
  await button(p, 'Refresh').click()
  await button(p, 'Add garment').click()
  await button(p, 'Use sample photo').click()
  await button(p, 'Continue').click()
  await p.getByLabel('Garment name').fill('Casting jacket')
  await button(p, 'Outerwear').click()
  await button(p, 'Save to wardrobe').click()
  await button(p, 'Edit garment').click()
  await p.getByLabel('Garment name').fill('Studio jacket')
  await button(p, 'Save changes').click()
  await expect(p.getByRole('heading', { name: 'Studio jacket' })).toBeVisible()
  await p.reload()
  await expect(p.locator('.tile').getByText('Studio jacket')).toBeVisible()
  await button(p, 'Settings').click()
  await button(p, 'Switch mode').click()
  await button(p, 'Continue with Local').click()
  await button(p, 'Continue to wardrobe').click()
  await expect(p.getByText('Your wardrobe is empty')).toBeVisible()
})
test('repair, theme and hosted validation', async ({ page: p }) => {
  await demo(p)
  await button(p, 'Looks').click()
  await button(p, 'Resolve entire outfit').click()
  await button(p, 'Remove all missing items').click()
  await button(p, 'Save repair').click()
  await expect(button(p, 'Resolve entire outfit')).toHaveCount(0)
  await button(p, 'Settings').click()
  await button(p, 'dark').click()
  await expect(p.locator('html')).toHaveAttribute('data-theme', 'dark')
  await inspect(p, 'Connect to Hosted Server')
  await p.getByLabel('Server URL').fill('http://bad.example')
  await button(p, 'Test connection').click()
  await expect(p.getByRole('alert')).toBeVisible()
  await p.getByLabel('Server URL').fill('https://example.test')
  await button(p, 'Test connection').click()
  await expect(p.getByText('Reachable')).toBeVisible()
})
test('video seeking and unseen', async ({ page: p }) => {
  await demo(p)
  await button(p, 'Runway').click()
  await button(p, 'Open review').first().click()
  await button(p, /00:08/).click()
  await expect
    .poll(() => p.locator('video').evaluate((v) => (v as HTMLVideoElement).currentTime))
    .toBeCloseTo(8)
  await button(p, 'Mark unseen').click()
  await expect(button(p, 'Undo unseen')).toBeVisible()
})
test('camera cleanup after route change', async ({ page: p }) => {
  await p.addInitScript(() => {
    const get = navigator.mediaDevices.getUserMedia.bind(navigator.mediaDevices)
    navigator.mediaDevices.getUserMedia = async (options) => {
      const stream = await get(options)
      Object.assign(window, { testStream: stream })
      return stream
    }
  })
  await demo(p)
  await inspect(p, 'Mirror — Camera Permission & Device Selection')
  await button(p, 'Allow webcam').click()
  await button(p, 'Calibrate').click()
  await button(p, 'Start live preview').click()
  await button(p, 'Wardrobe').click()
  expect(
    await p.evaluate(() =>
      (window as unknown as { testStream: MediaStream }).testStream
        .getTracks()
        .every((t) => t.readyState === 'ended'),
    ),
  ).toBe(true)
})
test('GLB viewer and fallback', async ({ page: p }) => {
  await demo(p)
  await inspect(p, '3D Garment Viewer')
  await expect(p.getByText('Model ready')).toBeVisible({ timeout: 15000 })
  await button(p, 'Back').last().click()
  await button(p, 'Reset').click()
  await button(p, 'Original photo').click()
  await expect(p.locator('.preview img').first()).toBeVisible()
  await inspect(p, '3D Viewer — UI States')
  await button(p, 'Graphics unavailable').click()
  await expect(p.getByRole('heading', { name: 'Graphics unavailable' })).toBeVisible()
})
test('responsive layout and dark contrast', async ({ page: p }, info) => {
  await demo(p)
  await button(p, 'Settings').click()
  await button(p, 'dark').click()
  await button(p, 'Wardrobe').click()
  await p.locator('.page').evaluate((el) => Promise.all(el.getAnimations().map((animation) => animation.finished)))
  for (const [width, height] of [
    [720, 520],
    [900, 700],
    [1366, 768],
    [1440, 900],
    [1440, 1024],
    [1920, 1080],
  ]) {
    await p.setViewportSize({ width, height })
    await expect
      .poll(() => p.locator('main').evaluate((e) => e.scrollWidth - e.clientWidth))
      .toBeLessThanOrEqual(1)
    await p.screenshot({ path: info.outputPath('dark-' + width + '-' + height + '.png') })
  }
})

test('anchor controls, cancellation, demo reset and keyboard navigation', async ({ page: p }) => {
  await demo(p)
  await inspect(p, 'Anchor Editor')
  const joint = button(p, 'Left shoulder')
  await joint.focus()
  await p.keyboard.press('ArrowRight')
  await expect(p.getByText('Left shoulder · 31%, 22%')).toBeVisible()
  await button(p, 'Save anchors').click()
  await expect(p.getByText('Outerwear · Verified anchors')).toBeVisible()
  await inspect(p, '3D Processing')
  await button(p, 'Cancel').click()
  await expect(p.getByRole('heading', { name: 'Wardrobe' })).toBeVisible()
  await p.keyboard.press('Control+4')
  await button(p, 'Reset Demo Data').click()
  await p.getByRole('dialog').getByRole('button', { name: 'Reset demo' }).click()
  await expect(p.locator('.tile')).toHaveCount(9)
  await expect(p.locator('.tile').getByText('Outerwear · Needs anchors')).toBeVisible()
})

test('each bundled model renders with a local GLB', async ({ page: p }) => {
  await demo(p)
  for (const label of ['Shirt', 'Dress', 'Trousers', 'Blazer']) {
    await inspect(p, '3D Garment Setup')
    await button(p, label).click()
    await button(p, 'Prepare example').click()
    await expect(p.getByText('Model ready')).toBeVisible({ timeout: 15000 })
    await button(p, 'Side').click()
    await button(p, 'Zoom in').click()
    await expect(p.locator('canvas')).toHaveCount(1)
  }
})

test('@production Demo Mode opens from Settings and reaches all 31 screens', async ({ page: p }) => {
  await p.goto('/')
  await p.locator('.splash').waitFor({ state: 'detached' })
  await button(p, 'Continue with Local').click()
  await button(p, 'Continue to wardrobe').click()
  await expect(p.getByText('Your wardrobe is empty')).toBeVisible()
  await expect(p.locator('.demo-badge')).toHaveCount(0)
  await button(p, 'Settings').click()
  await button(p, 'Open Demo Mode').click()
  await expect(p.locator('.demo-badge')).toHaveText('Demo Mode')
  await expect(p.locator('.tile')).toHaveCount(9)
  expect(new Set(frames.map((f) => f[2])).size).toBe(31)
  for (const [route, name] of frames) {
    await inspect(p, name)
    const processing = ['processing', 'analysis', 'download', 'preparing'].includes(route)
    await expect(p.locator(processing ? 'main h2' : 'main h1').first()).toBeVisible()
    if (route === 'runway') await expect(p.locator('.session')).toHaveCount(3)
  }
  for (const route of Object.keys(boards) as (keyof typeof boards)[]) {
    const name = frames.find((f) => f[0] === route)![1]
    for (const state of boards[route]) {
      await inspect(p, name)
      await button(p, state).click()
      await expect(p.getByText('Demo · ' + state, { exact: false })).toBeVisible()
      if (await p.getByRole('dialog').count()) await button(p, 'Close dialog').click()
    }
  }
})

test('@production Demo Mode is isolated, resettable and restores the previous mode', async ({ page: p }) => {
  await p.goto('/')
  await p.locator('.splash').waitFor({ state: 'detached' })
  await button(p, 'Continue with Local').click()
  await button(p, 'Continue to wardrobe').click()
  await button(p, 'Add garment').click()
  await p.locator('input[type=file]').setInputFiles('public/garments/ivory.webp')
  await button(p, 'Continue').click()
  await button(p, 'Tops').click()
  await button(p, 'Save to wardrobe').click()
  await expect(p.getByText('Garment saved')).toBeVisible()
  await button(p, 'Wardrobe').click()
  await expect(p.locator('.tile')).toHaveCount(1)

  const external: string[] = []
  p.on('request', (request) => {
    const url = new URL(request.url())
    if (url.protocol.startsWith('http') && !['127.0.0.1', 'localhost'].includes(url.hostname))
      external.push(request.url())
  })

  await button(p, 'Settings').click()
  await button(p, 'Open Demo Mode').click()
  await expect(p.locator('.tile')).toHaveCount(9)

  await button(p, 'Add garment').click()
  await button(p, 'Use sample photo').click()
  await button(p, 'Continue').click()
  await p.getByLabel('Garment name').fill('Demo only jacket')
  await button(p, 'Outerwear').click()
  await button(p, 'Save to wardrobe').click()
  await expect(p.getByText('Garment saved')).toBeVisible()
  await button(p, 'Wardrobe').click()
  await expect(p.locator('.tile')).toHaveCount(10)

  await button(p, 'Settings').click()
  await button(p, 'Reset Demo Data').click()
  await p.getByRole('dialog').getByRole('button', { name: 'Reset demo' }).click()
  await expect(p.locator('.tile')).toHaveCount(9)

  await button(p, 'Settings').click()
  await button(p, 'Exit Demo Mode').click()
  await expect(p.locator('.demo-badge')).toHaveCount(0)
  await expect(button(p, /Inspector/)).toHaveCount(0)
  await expect(p.locator('.tile')).toHaveCount(1)
  await expect(p.locator('.tile').getByText('ivory')).toBeVisible()
  await p.reload()
  await expect(p.locator('.tile')).toHaveCount(1)
  await expect(p.locator('.demo-badge')).toHaveCount(0)
  expect(external).toEqual([])
})
