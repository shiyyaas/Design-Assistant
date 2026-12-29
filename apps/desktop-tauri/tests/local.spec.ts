import { test, expect, type Page } from '@playwright/test'

const button = (p: Page, name: string | RegExp) =>
  p.getByRole('button', { name, exact: typeof name === 'string' })

async function local(p: Page) {
  await p.goto('/')
  await p.locator('.splash').waitFor({ state: 'detached' })
  await button(p, 'Continue with Local').click()
  await expect(p.getByText('Local processing · Ready')).toBeVisible()
  await button(p, 'Continue to wardrobe').click()
}

async function sample(p: Page, middling: boolean) {
  const src = await p.locator('.preview img').first().getAttribute('src')
  return p.evaluate(
    async ({ src, middling }) => {
      const image = new Image()
      image.src = src!
      await image.decode()
      const canvas = document.createElement('canvas')
      canvas.width = image.naturalWidth
      canvas.height = image.naturalHeight
      const context = canvas.getContext('2d')!
      context.drawImage(image, 0, 0)
      const x = middling ? canvas.width >> 1 : 2
      const y = middling ? canvas.height >> 1 : 2
      return { width: canvas.width, alpha: context.getImageData(x, y, 1, 1).data[3] }
    },
    { src, middling },
  )
}

async function imported(p: Page) {
  await button(p, 'Add garment').click()
  await p.locator('input[type=file]').setInputFiles('public/garments/ivory.webp')
  await button(p, 'Continue').click()
  await expect(p.getByRole('heading', { name: 'Import review' })).toBeVisible({ timeout: 90000 })
}

// These need the real worker: build with VITE_LOCAL_WORKER_URL and VITE_LOCAL_WORKER_TOKEN.
test.describe('@local', () => {
  test('@local cuts the garment out on this device', async ({ page: p }) => {
    await local(p)
    await imported(p)

    const corner = await sample(p, false)
    expect(corner.width).toBeGreaterThan(32)
    expect(corner.alpha).toBe(0)
    expect((await sample(p, true)).alpha).toBeGreaterThan(0)

    await button(p, 'Save to wardrobe').click()
    await expect(p.getByText('Garment saved')).toBeVisible({ timeout: 30000 })
    await button(p, 'Wardrobe').click()
    await expect(p.locator('.tile')).toHaveCount(1)
  })

  test('@local keeps the original photo after saving', async ({ page: p }) => {
    await local(p)
    await imported(p)
    await button(p, 'Save to wardrobe').click()
    await expect(p.getByText('Garment saved')).toBeVisible({ timeout: 30000 })

    await button(p, 'Original').click()
    expect((await sample(p, false)).alpha).toBe(255)
    await button(p, 'Cutout').click()
    expect((await sample(p, true)).alpha).toBeGreaterThan(0)
  })

  test('@local analyses a runway clip instead of only saving it', async ({ page: p }) => {
    await local(p)
    await button(p, 'Runway').click()
    await button(p, /Upload video|Upload clip/).first().click()
    await p.locator('input[type=file]').setInputFiles('public/fixtures/walk.mp4')
    await expect(button(p, 'Start analysis')).toBeEnabled({ timeout: 60000 })
    await button(p, 'Start analysis').click()
    await expect(p.getByText('7-day retention')).toBeVisible({ timeout: 180000 })
    await expect(p.getByText('Local playback only')).toHaveCount(0)
    await button(p, 'Runway').click()
    await expect(p.locator('.session')).toHaveCount(1)
  })
})
