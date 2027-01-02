const { defineConfig } = require('@playwright/test')

const baseURL = 'http://127.0.0.1:' + (process.env.SERVER_PORT || 8080)
module.exports = defineConfig({
  workers: 1,
  timeout: 60000,
  expect: { timeout: 8000 },
  reporter: 'list',
  use: {
    baseURL,
    channel: process.env.PCGEAR_BROWSER || undefined,
    viewport: { width: 1440, height: 900 },
    headless: true,
    actionTimeout: 10000,
    navigationTimeout: 20000
  },
  webServer: {
    command: 'java -jar ../E-CommercePlatform/target/E-CommercePlatform-*.jar',
    url: baseURL + '/auth/login',
    timeout: 120000,
    reuseExistingServer: process.env.PCGEAR_REUSE_SERVER === "true"
  }
})
