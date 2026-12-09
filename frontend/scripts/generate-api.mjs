// Regenerates the typed API from the gateway's OpenAPI documents (backend must be running):
//   npm run api:generate            (gateway at http://localhost:8080)
//   API_DOCS_URL=http://host:8080 npm run api:generate
import { writeFileSync } from 'node:fs';
import openapiTS, { astToString } from 'openapi-typescript';

const base = process.env.API_DOCS_URL ?? 'http://localhost:8080';
const services = ['auth', 'academic', 'learning', 'media', 'billing', 'insight', 'notification'];

for (const service of services) {
  const url = new URL(`/v3/api-docs/${service}`, base);
  const ast = await openapiTS(url);
  const banner = `// Generated from ${url.pathname} by scripts/generate-api.mjs. Do not edit by hand.\n`;
  writeFileSync(`src/api/schema/${service}.ts`, banner + astToString(ast));
  console.log(`${service}: src/api/schema/${service}.ts`);
}
