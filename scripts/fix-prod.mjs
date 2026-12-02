#!/usr/bin/env node
/**
 * fix-prod.mjs — one-command recovery for the prod worker (https://cdlms.athawaleharshdeep.workers.dev).
 *
 * The worker bundle bakes BACKEND_URL at build time, and quick tunnels (*.trycloudflare.com)
 * are ephemeral — when the tunnel dies, every /api call on prod returns 530 and sign-in/sign-up
 * break. This script:
 *   1. probes prod login; if OK, exits
 *   2. makes sure the backend is up on :8080 (starts it detached if not)
 *   3. makes sure a quick tunnel to :8080 is alive (starts a new one if not)
 *   4. redeploys the worker with BACKEND_URL=<tunnel URL>
 *   5. re-probes prod and prints the result
 *
 * Usage:  node scripts/fix-prod.mjs
 */
import { spawn, execSync } from 'node:child_process';
import { existsSync, readFileSync, writeFileSync, openSync } from 'node:fs';

const ROOT = 'C:/Users/Harshdeep Athawale/OneDrive/Documents/Projects/Clinic and Diagnostic Lab Management System';
const FRONTEND = `${ROOT}/frontend`;
const BACKEND = `${ROOT}/backend`;
const CLOUDFLARED = 'C:/Program Files (x86)/cloudflared/cloudflared.exe';
const PROD = 'https://cdlms.athawaleharshdeep.workers.dev';
// 4000, not 8080: another project (the "hub" app) owns 8080.
const BACKEND_PORT = 4000;
const BACKEND_ORIGIN = `http://localhost:${BACKEND_PORT}`;
// 55432, not 5432: a native PostgreSQL instance owns 5432/5433 with different credentials.
// The dev database runs in docker on 55432 (docker run -p 55432:5432 postgres:17-alpine).
const DB_URL = 'jdbc:postgresql://localhost:55432/cdlms';
const STATE = `${ROOT}/scripts/.prod-tunnel.json`; // { url, pid }
const TUNNEL_LOG = 'C:/tmp/cdlms-tunnel.log';
const BACKEND_LOG = 'C:/tmp/cdlms-backend.log';
const H = { 'Content-Type': 'application/json', 'X-CSRF-Protection': '1' };
const CREDS = JSON.stringify({ email: 'patient@demo.cdlms.dev', password: 'Demo@12345' });

const sleep = (ms) => new Promise((r) => setTimeout(r, ms));

async function probeLogin(base) {
  try {
    const r = await fetch(`${base}/api/auth/login`, { method: 'POST', headers: H, body: CREDS });
    return r.status;
  } catch {
    return 0;
  }
}

async function waitFor(fn, ms, label) {
  const end = Date.now() + ms;
  while (Date.now() < end) {
    if (await fn()) return true;
    await sleep(3000);
  }
  console.log(`  !! timed out waiting for ${label}`);
  return false;
}

function startBackend() {
  const out = openSync(BACKEND_LOG, 'a');
  const p = spawn('cmd.exe', ['/c', 'mvnw.cmd', 'spring-boot:run', '-Dspring-boot.run.profiles=dev',
    `-Dspring-boot.run.arguments=--server.port=${BACKEND_PORT}`,
    '-Dspring-boot.run.jvmArguments=-Djdk.net.unixdomain.tmpdir=C:\\tmp'],
    { cwd: BACKEND, detached: true, stdio: ['ignore', out, out], windowsHide: true,
      env: { ...process.env, DATABASE_URL: DB_URL, DATABASE_USERNAME: 'cdlms', DATABASE_PASSWORD: 'cdlms' } });
  p.unref();
  console.log(`  started backend on :${BACKEND_PORT} (pid ${p.pid}), log: ${BACKEND_LOG}`);
}

function startTunnel() {
  // kill the previous tunnel if we recorded one
  if (existsSync(STATE)) {
    try {
      const prev = JSON.parse(readFileSync(STATE, 'utf8'));
      if (prev.pid) process.kill(prev.pid);
    } catch { /* already dead */ }
  }
  const out = openSync(TUNNEL_LOG, 'w');
  // --protocol http2: QUIC (UDP 2053) is throttled on this network; fall back to TCP/443.
  const p = spawn(CLOUDFLARED, ['tunnel', '--url', BACKEND_ORIGIN, '--protocol', 'http2', '--no-autoupdate'],
    { detached: true, stdio: ['ignore', out, out], windowsHide: true });
  p.unref();
  writeFileSync(STATE, JSON.stringify({ url: null, pid: p.pid }));
  console.log(`  started quick tunnel (pid ${p.pid}), log: ${TUNNEL_LOG}`);
  return p.pid;
}

async function readTunnelUrl() {
  for (let i = 0; i < 30; i++) {
    try {
      const log = readFileSync(TUNNEL_LOG, 'utf8');
      const m = log.match(/https:\/\/[a-z0-9-]+\.trycloudflare\.com/);
      if (m) return m[0];
    } catch { /* log not there yet */ }
    await sleep(2000);
  }
  return null;
}

function deploy(backendUrl) {
  console.log(`  deploying worker with BACKEND_URL=${backendUrl} ...`);
  execSync('npx vinext-cloudflare deploy --message "chore(prod): repoint /api rewrites at live tunnel backend"', {
    cwd: FRONTEND,
    env: { ...process.env, BACKEND_URL: backendUrl },
    stdio: 'pipe',
    maxBuffer: 64 * 1024 * 1024,
    timeout: 15 * 60 * 1000,
  });
  console.log('  deploy finished');
}

// ---------------------------------------------------------------- main
const prodStatus = await probeLogin(PROD);
console.log(`prod login probe: ${prodStatus}`);
if (prodStatus === 200) {
  console.log('prod is healthy — nothing to do.');
  process.exit(0);
}

console.log('prod is broken — recovering...');

// 1. backend on :8090
if ((await probeLogin(BACKEND_ORIGIN)) !== 200) {
  console.log(`backend on :${BACKEND_PORT} is down — starting it (detached)...`);
  startBackend();
  const ok = await waitFor(async () => (await probeLogin(BACKEND_ORIGIN)) === 200, 240_000, `backend on :${BACKEND_PORT}`);
  if (!ok) { console.log('backend did not come up; see ' + BACKEND_LOG); process.exit(1); }
  console.log('  backend is up');
} else {
  console.log(`  backend on :${BACKEND_PORT} is up`);
}

// 2. tunnel
let url = null;
if (existsSync(STATE)) {
  try { url = JSON.parse(readFileSync(STATE, 'utf8')).url; } catch { /* ignore */ }
}
if (url && (await probeLogin(url)) === 200) {
  console.log(`  existing tunnel is alive: ${url}`);
} else {
  console.log('  tunnel is dead/missing — starting a fresh quick tunnel...');
  startTunnel();
  url = await readTunnelUrl();
  if (!url) { console.log('  could not read tunnel URL from ' + TUNNEL_LOG); process.exit(1); }
  const ok = await waitFor(async () => (await probeLogin(url)) === 200, 60_000, `tunnel ${url}`);
  if (!ok) { console.log(`  tunnel ${url} did not come up`); process.exit(1); }
  const st = existsSync(STATE) ? JSON.parse(readFileSync(STATE, 'utf8')) : {};
  st.url = url;
  writeFileSync(STATE, JSON.stringify(st));
  console.log(`  tunnel is up: ${url}`);
}

// 3. redeploy the worker with the live tunnel URL baked in
deploy(url);

// 4. verify prod
const after = await probeLogin(PROD);
console.log(`prod login probe after deploy: ${after}`);
console.log(after === 200 ? 'PROD FIXED ✅' : 'PROD STILL BROKEN ❌');
process.exit(after === 200 ? 0 : 1);
