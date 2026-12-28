import { defineConfig } from '@playwright/test'
export default defineConfig({
  testDir: './tests',
  workers: 1,
  timeout: 90000,
  use: {
    channel: 'chrome',
    baseURL: 'http://127.0.0.1:1420',
    viewport: { width: 1440, height: 1024 },
    reducedMotion: 'reduce',
    launchOptions: {
      args: [
        '--use-fake-device-for-media-stream',
        '--use-fake-ui-for-media-stream',
        '--enable-unsafe-swiftshader',
      ],
    },
  },
  webServer: { command: 'npm run preview', url: 'http://127.0.0.1:1420', reuseExistingServer: false },
  reporter: [['list'], ['html', { open: 'never' }]],
})
