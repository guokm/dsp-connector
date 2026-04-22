#!/usr/bin/env node

import { spawn } from "node:child_process";
import path from "node:path";
import { fileURLToPath } from "node:url";

const __filename = fileURLToPath(import.meta.url);
const __dirname = path.dirname(__filename);
const projectRoot = path.resolve(__dirname, "..");
const nextBin = path.join(projectRoot, "node_modules", "next", "dist", "bin", "next");
const args = process.argv.slice(2);

const CONSOLE_ROUTES = [
  "/home",
  "/catalog",
  "/applications",
  "/publish",
  "/approvals",
  "/tenant",
  "/partners",
  "/identity",
  "/wallet",
  "/subscriptions",
  "/governance",
  "/audit"
];

let warmupStarted = false;
let shuttingDown = false;

const nextProcess = spawn(process.execPath, [nextBin, "dev", ...args], {
  cwd: projectRoot,
  env: process.env,
  stdio: ["inherit", "pipe", "pipe"]
});

nextProcess.stdout.on("data", (chunk) => {
  process.stdout.write(chunk);
  maybeStartWarmup(chunk.toString());
});

nextProcess.stderr.on("data", (chunk) => {
  process.stderr.write(chunk);
  maybeStartWarmup(chunk.toString());
});

nextProcess.on("exit", (code, signal) => {
  if (!shuttingDown) {
    process.exit(code ?? (signal ? 1 : 0));
  }
});

for (const signal of ["SIGINT", "SIGTERM"]) {
  process.on(signal, () => {
    shuttingDown = true;
    nextProcess.kill(signal);
  });
}

function maybeStartWarmup(output) {
  if (warmupStarted || !/Ready in/.test(output)) {
    return;
  }
  warmupStarted = true;
  const port = resolvePort(args);
  const baseUrl = `http://127.0.0.1:${port}`;

  setTimeout(() => {
    void warmRoutes(baseUrl);
  }, 300);
}

function resolvePort(cliArgs) {
  const portIndex = cliArgs.findIndex((arg) => arg === "--port" || arg === "-p");
  if (portIndex >= 0 && cliArgs[portIndex + 1]) {
    return cliArgs[portIndex + 1];
  }

  const inlinePort = cliArgs.find((arg) => arg.startsWith("--port="));
  if (inlinePort) {
    return inlinePort.slice("--port=".length);
  }

  return process.env.PORT || "3000";
}

async function warmRoutes(baseUrl) {
  const startedAt = Date.now();
  console.log(`[warmup] Precompiling ${CONSOLE_ROUTES.length} console routes on ${baseUrl}`);

  await runWithConcurrency(CONSOLE_ROUTES, 4, async (route) => {
    const routeStartedAt = Date.now();
    try {
      const response = await fetch(`${baseUrl}${route}`, {
        headers: {
          "x-enterprise-space-warmup": "1"
        },
        signal: AbortSignal.timeout(30000)
      });
      const elapsed = Date.now() - routeStartedAt;
      console.log(`[warmup] ${route} ${response.status} ${elapsed}ms`);
    } catch (error) {
      const elapsed = Date.now() - routeStartedAt;
      const message = error instanceof Error ? error.message : "request failed";
      console.warn(`[warmup] ${route} failed after ${elapsed}ms: ${message}`);
    }
  });

  console.log(`[warmup] Done in ${Date.now() - startedAt}ms`);
}

async function runWithConcurrency(items, limit, task) {
  let cursor = 0;
  const workers = Array.from({ length: Math.min(limit, items.length) }, async () => {
    while (cursor < items.length) {
      const item = items[cursor];
      cursor += 1;
      await task(item);
    }
  });

  await Promise.all(workers);
}
