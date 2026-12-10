# Frontend

Angular 21 (standalone components and signals) for the logic assistant. UI texts are in Spanish.

```bash
npm ci --legacy-peer-deps   # npm 10 trips over a vitest peer set without the flag
npm start                   # http://localhost:4200, proxies /api to logic-api on :8080
npm test                    # component tests (Vitest)
npm run e2e                 # Playwright: starts logic-api from its jar on :8181 and the app on :4300
npm run examples            # regenerate public/examples.json from bank/public
```

`npm run e2e` needs `./mvnw package` first, for the API jar. A deployment sets
`window.LOGIC_API_URL` in `public/config.js` when the API is on another origin.
