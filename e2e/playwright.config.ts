import { defineConfig, devices } from '@playwright/test';

const BACKEND = 'http://localhost:8080';
const FRONTEND = 'http://localhost:4200';

/**
 * Arranca backend (Spring Boot) y frontend (ng serve) si no están ya levantados.
 * Los datos son los sintéticos de backend/src/main/resources/import.sql, con
 * "hoy" fijado en 2026-10-15.
 */
export default defineConfig({
  testDir: './tests',
  fullyParallel: true,
  forbidOnly: !!process.env['CI'],
  retries: process.env['CI'] ? 1 : 0,
  reporter: [['list'], ['html', { open: 'never' }]],
  use: {
    baseURL: FRONTEND,
    trace: 'retain-on-failure',
  },
  projects: [
    {
      name: 'api',
      testMatch: /api-.*\.spec\.ts/,
      use: { baseURL: BACKEND },
    },
    {
      name: 'chromium',
      testIgnore: /api-.*\.spec\.ts/,
      use: { ...devices['Desktop Chrome'] },
    },
  ],
  webServer: [
    {
      command: './mvnw -q spring-boot:run',
      cwd: '../backend',
      url: `${BACKEND}/actuator/health`,
      timeout: 180_000,
      reuseExistingServer: !process.env['CI'],
    },
    {
      command: 'npm start -- --port 4200',
      cwd: '../frontend',
      url: FRONTEND,
      timeout: 120_000,
      reuseExistingServer: !process.env['CI'],
    },
  ],
});
