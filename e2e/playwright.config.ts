import { resolve } from 'node:path'
import { defineConfig, devices } from '@playwright/test'

const buildDir = resolve(import.meta.dirname, 'build')
const appUrl = 'http://localhost:8450'
const isCI = !!process.env.CI

export default defineConfig({
  testDir: 'tests',
  outputDir: `${buildDir}/results`,
  reporter: [['list'], ['html', { outputFolder: `${buildDir}/report`, open: 'never' }]],
  fullyParallel: true,
  forbidOnly: isCI,
  retries: isCI ? 1 : 0,
  use: {
    ...devices['Desktop Chrome'],
    baseURL: appUrl,
    actionTimeout: 10_000,
    trace: 'retain-on-failure',
  },
  webServer: {
    // installed by ./gradlew :e2e:installDist
    command: 'install/e2e-app/bin/e2e-app',
    cwd: buildDir,
    url: `${appUrl}/actuator/health`,
    timeout: 120_000,
    reuseExistingServer: !isCI,
    gracefulShutdown: { signal: 'SIGTERM', timeout: 10_000 },
  },
})
