import { defineConfig, devices } from '@playwright/test';

/**
 * E2E against the real stack: logic-api from its jar (build it first with ./mvnw package) and
 * the Angular dev server, which proxies /api to it. Own ports (8181, 4300), so a running dev
 * stack does not get in the way. PW_CHANNEL=chrome uses an installed Chrome
 * instead of Playwright's Chromium.
 */
const java = process.env['JAVA_HOME'] ? `"${process.env['JAVA_HOME']}/bin/java"` : 'java';

export default defineConfig({
  testDir: './e2e',
  timeout: 60_000,
  retries: process.env['CI'] ? 1 : 0,
  reporter: process.env['CI'] ? [['list'], ['html', { open: 'never' }]] : 'list',
  use: {
    baseURL: 'http://localhost:4300',
    channel: process.env['PW_CHANNEL'],
    trace: 'retain-on-failure',
  },
  projects: [{ name: 'chromium', use: { ...devices['Desktop Chrome'] } }],
  webServer: [
    {
      command: `${java} -jar ../logic-api/target/logic-api-0.1.0-SNAPSHOT.jar --server.port=8181`,
      url: 'http://localhost:8181/actuator/health',
      timeout: 120_000,
      reuseExistingServer: !process.env['CI'],
    },
    {
      command: 'npx ng serve --port 4300 --proxy-config e2e/proxy.e2e.json',
      url: 'http://localhost:4300',
      timeout: 180_000,
      reuseExistingServer: !process.env['CI'],
    },
  ],
});
