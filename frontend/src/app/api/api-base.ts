import { InjectionToken } from '@angular/core';

/**
 * Base URL of logic-api. Empty: same origin (the dev server proxies /api to localhost:8080). A
 * deployment sets window.LOGIC_API_URL in public/config.js, e.g. "https://api.example.com".
 */
export const API_BASE = new InjectionToken<string>('API_BASE', {
  providedIn: 'root',
  factory: () => (globalThis as { LOGIC_API_URL?: string }).LOGIC_API_URL ?? '',
});
