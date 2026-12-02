#!/usr/bin/env node
/**
 * start-local.mjs — start the whole CDLMS stack locally, fully detached (survives this script):
 *   - PostgreSQL + Mailpit must already run via `docker compose up -d` (ports 5432 / 1025 / 8025)
 *   - backend on :4000 (NOT 8080 — a scratch app squats there), dev profile, detached
 *   - frontend (Next.js) on :3000, with BACKEND_URL=http://localhost:4000 so /api proxies correctly
 *
 * Usage:  node scripts/start-local.mjs
 * Then:   node scripts/fix-prod.mjs   (starts the tunnel to :4000 + redeploys the prod worker)
 */
import { spawn } from 'node:child_process';
import { openSync } from 'node:fs';

const ROOT = 'C:/Users/Harshdeep Athawale/OneDrive/Documents/Projects/Clinic and Diagnostic Lab Management System';
// 4000, not 8080: another project (the "hub" app) owns 8080.
const BACKEND_PORT = 4000;
// 55432, not 5432: a native PostgreSQL instance owns 5432/5433 with different credentials.
// Dev database: docker run -d --name cdlms-pg -p 55432:5432 -e POSTGRES_DB=cdlms -e POSTGRES_USER=cdlms -e POSTGRES_PASSWORD=cdlms postgres:17-alpine
const DB_ENV = { DATABASE_URL: 'jdbc:postgresql://localhost:55432/cdlms', DATABASE_USERNAME: 'cdlms', DATABASE_PASSWORD: 'cdlms' };

function detached(cmd, args, cwd, log, extraEnv = {}) {
  const out = openSync(log, 'a');
  const p = spawn(cmd, args, {
    cwd,
    detached: true,
    stdio: ['ignore', out, out],
    windowsHide: true,
    env: { ...process.env, ...extraEnv },
  });
  p.unref();
  console.log(`started pid ${p.pid}: ${cmd} ${args.join(' ')}  (log: ${log})`);
}

detached('cmd.exe', ['/c', 'mvnw.cmd', 'spring-boot:run', '-Dspring-boot.run.profiles=dev',
  `-Dspring-boot.run.arguments=--server.port=${BACKEND_PORT}`,
  '-Dspring-boot.run.jvmArguments=-Djdk.net.unixdomain.tmpdir=C:\\tmp'],
  `${ROOT}/backend`, 'C:/tmp/cdlms-backend.log', DB_ENV);

detached('cmd.exe', ['/c', 'npm', 'run', 'dev'], `${ROOT}/frontend`, 'C:/tmp/cdlms-frontend.log',
  { BACKEND_URL: `http://localhost:${BACKEND_PORT}` });

console.log(`\nbackend -> http://localhost:${BACKEND_PORT}   frontend -> http://localhost:3000`);
console.log('mailpit inbox -> http://localhost:8025   postgres -> localhost:5432');
