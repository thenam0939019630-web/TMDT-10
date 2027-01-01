const { defineConfig } = require('@playwright/test')

module.exports = defineConfig({
  workers: 1,
  timeout: 60000,
  expect: { timeout: 8000 },
  reporter: 'list',
  use: {
    baseURL: 'http://127.0.0.1:8080',
    viewport: { width: 1440, height: 900 },
    headless: true,
    actionTimeout: 10000,
    navigationTimeout: 20000
  },
  webServer: {
    command: 'java -jar ../E-CommercePlatform/target/E-CommercePlatform-*.jar',
    url: 'http://127.0.0.1:8080/auth/login',
    timeout: 120000,
    reuseExistingServer: false
  }
})
