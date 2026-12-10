// Writes public/config.js with the API URL from the API_URL environment variable (set in the
// Cloudflare Pages project). Without it the app calls the API on its own origin.
import { writeFileSync } from 'node:fs';

const url = (process.env.API_URL ?? '').trim().replace(/\/+$/, '');
if (url && !/^https?:\/\/[^\s'"]+$/.test(url)) {
  throw new Error(`API_URL is not a URL: ${url}`);
}
writeFileSync(
  new URL('../public/config.js', import.meta.url),
  `// Written by scripts/write-config.mjs at build time.\nwindow.LOGIC_API_URL = '${url}';\n`,
);
console.log(`config.js → ${url || '(same origin)'}`);
