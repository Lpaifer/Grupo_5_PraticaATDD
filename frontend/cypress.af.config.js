import { defineConfig } from 'cypress'
import process from 'node:process'

export default defineConfig({
  video: true,
  screenshotOnRunFailure: true,
  responseTimeout: 120000,
  reporter: 'junit',
  reporterOptions: { mochaFile: 'cypress/reports/af-[hash].xml', toConsole: true },
  env: { senhaAf: process.env.AF_DEMO_PASSWORD || 'AfGrupo5Demo!' },
  e2e: {
    baseUrl: process.env.CYPRESS_BASE_URL || 'http://localhost:5173',
    supportFile: false,
    specPattern: 'cypress/af/**/*.cy.js',
  },
})
