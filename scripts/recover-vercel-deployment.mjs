#!/usr/bin/env node
/**
 * Recover source files from a Vercel CLI deployment (e.g. v1.23.2) when the local
 * project folder has been lost.
 *
 * Usage:
 *   VERCEL_TOKEN=... node scripts/recover-vercel-deployment.mjs \
 *     --out ./recovered-v1.23.2 \
 *     --dry-run
 *
 *   VERCEL_TOKEN=... node scripts/recover-vercel-deployment.mjs \
 *     --out ./recovered-v1.23.2
 *
 * Safety guarantees:
 * - Read-only against Vercel API (GET only; never modifies or deletes deployments).
 * - Automatically SKIPS .env, .env.* (except .env.example), keys, certs,
 *   service-account JSONs, .git, node_modules, .next, .vercel, and public/uploads.
 * - Guards against path traversal outside --out.
 * - Never prints VERCEL_TOKEN or downloaded file contents.
 * - Zero external dependencies (requires Node.js 18+ for global fetch).
 */

import fs from "node:fs";
import path from "node:path";

const DEFAULT_DEPLOYMENT_ID = "dpl_HnfRZk11qPgks7EzhML3JeG13BB9";
const DEFAULT_TEAM_ID = "team_Im3INeF9dvqVSsHOFPyK2wX5";
const DEFAULT_CONCURRENCY = 4;
const MAX_RETRIES = 4;

function parseArgs(argv) {
  const args = {
    deploymentId: DEFAULT_DEPLOYMENT_ID,
    teamId: DEFAULT_TEAM_ID,
    outDir: "./recovered-v1.23.2",
    concurrency: DEFAULT_CONCURRENCY,
    dryRun: false,
    rootNode: "src",
  };

  for (let i = 0; i < argv.length; i++) {
    const token = argv[i];
    if (token === "--deployment" && argv[i + 1]) {
      args.deploymentId = argv[++i];
    } else if (token === "--team" && argv[i + 1]) {
      args.teamId = argv[++i];
    } else if (token === "--out" && argv[i + 1]) {
      args.outDir = argv[++i];
    } else if (token === "--concurrency" && argv[i + 1]) {
      const n = Number(argv[++i]);
      if (!Number.isInteger(n) || n < 1 || n > 12) {
        throw new Error("--concurrency must be an integer between 1 and 12");
      }
      args.concurrency = n;
    } else if (token === "--root" && argv[i + 1]) {
      args.rootNode = argv[++i];
    } else if (token === "--dry-run") {
      args.dryRun = true;
    } else if (token === "--help" || token === "-h") {
      console.log(
        [
          "Usage: VERCEL_TOKEN=... node scripts/recover-vercel-deployment.mjs [options]",
          "",
          "Options:",
          `  --deployment <id>   Vercel deployment ID (default: ${DEFAULT_DEPLOYMENT_ID})`,
          `  --team <id>         Vercel team ID (default: ${DEFAULT_TEAM_ID})`,
          "  --out <dir>         Output directory (default: ./recovered-v1.23.2)",
          `  --concurrency <n>   Parallel downloads 1..12 (default: ${DEFAULT_CONCURRENCY})`,
          "  --root <name>       Top-level source tree node (default: src)",
          "  --dry-run           List files and skipped secrets without downloading",
        ].join("\n"),
      );
      process.exit(0);
    } else {
      throw new Error(`Unknown option: ${token}`);
    }
  }

  return args;
}

function shouldSkipPath(relPath) {
  const normalized = relPath.replaceAll("\\", "/").replace(/^\/+/, "");
  const segments = normalized.split("/");
  const base = segments[segments.length - 1] ?? "";
  const lower = base.toLowerCase();

  // Never recover environment files containing secrets
  if ((lower === ".env" || lower.startsWith(".env.")) && lower !== ".env.example") {
    return "env-secret";
  }

  // Skip build caches, VCS metadata, dependencies, local uploads
  const blockedDirs = new Set([".git", "node_modules", ".next", ".vercel", ".turbo", ".cache"]);
  if (segments.some((seg) => blockedDirs.has(seg))) {
    return "excluded-dir";
  }
  if (normalized === "public/uploads" || normalized.startsWith("public/uploads/")) {
    return "local-uploads";
  }

  // Skip private keys, certificates, and credential JSONs
  if (/\.(pem|key|p12|pfx|jks|keystore)$/i.test(base)) {
    return "key-or-cert";
  }
  if (/service[-_]?account.*\.json$/i.test(base) || /firebase-adminsdk.*\.json$/i.test(base)) {
    return "credential-json";
  }

  // Skip macOS/OS noise
  if (base === ".DS_Store" || base === "Thumbs.db") {
    return "os-junk";
  }

  return null;
}

function collectFiles(nodes, prefix = "", out = []) {
  for (const node of nodes ?? []) {
    const rel = prefix ? `${prefix}/${node.name}` : node.name;
    if (node.type === "directory") {
      collectFiles(node.children, rel, out);
    } else if (node.type === "file" && node.uid) {
      out.push({ relPath: rel, uid: node.uid, mode: node.mode ?? null });
    }
  }
  return out;
}

function sleep(ms) {
  return new Promise((resolve) => setTimeout(resolve, ms));
}

async function fetchJsonWithRetry(url, token) {
  let attempt = 0;
  while (true) {
    attempt++;
    const res = await fetch(url, {
      method: "GET",
      headers: { Authorization: `Bearer ${token}` },
    });

    if (res.ok) {
      return await res.json();
    }

    const retryable = res.status === 429 || res.status >= 500;
    if (!retryable || attempt > MAX_RETRIES) {
      const snippet = (await res.text().catch(() => "")).slice(0, 200);
      throw new Error(`HTTP ${res.status} for ${url}: ${snippet}`);
    }

    const retryAfterSec = Number(res.headers.get("retry-after"));
    const delayMs = Number.isFinite(retryAfterSec) && retryAfterSec > 0
      ? retryAfterSec * 1000
      : Math.min(10_000, 600 * 2 ** (attempt - 1));
    await sleep(delayMs);
  }
}

async function run() {
  const args = parseArgs(process.argv.slice(2));
  const token = process.env.VERCEL_TOKEN?.trim();
  if (!token) {
    console.error("ERROR: VERCEL_TOKEN environment variable is required.");
    console.error("Create a temporary token at https://vercel.com/account/tokens and revoke it afterwards.");
    process.exit(1);
  }

  const teamQuery = args.teamId ? `?teamId=${encodeURIComponent(args.teamId)}` : "";
  const listUrl = `https://api.vercel.com/v6/deployments/${encodeURIComponent(args.deploymentId)}/files${teamQuery}`;

  console.log(`Listing files for deployment ${args.deploymentId} (team: ${args.teamId || "personal"})...`);
  const tree = await fetchJsonWithRetry(listUrl, token);
  const topNodes = Array.isArray(tree) ? tree : [];

  const rootEntry = topNodes.find((n) => n.name === args.rootNode && n.type === "directory");
  if (!rootEntry) {
    const names = topNodes.map((n) => `${n.name} (${n.type})`).join(", ");
    throw new Error(`Top-level directory "${args.rootNode}" not found. Found: ${names || "(empty)"}`);
  }

  const allFiles = collectFiles(rootEntry.children);
  const toDownload = [];
  const skipped = [];

  for (const item of allFiles) {
    const reason = shouldSkipPath(item.relPath);
    if (reason) {
      skipped.push({ relPath: item.relPath, reason });
    } else {
      toDownload.push(item);
    }
  }

  console.log(`Found ${allFiles.length} total files under "${args.rootNode}/".`);
  console.log(`Will recover: ${toDownload.length} | Skipped (safety/ignore): ${skipped.length}`);

  if (skipped.length > 0) {
    console.log("Skipped entries:");
    for (const s of skipped) {
      console.log(`  - [SKIP:${s.reason}] ${s.relPath}`);
    }
  }

  if (args.dryRun) {
    console.log("\nDry-run complete. Re-run without --dry-run to download source files.");
    return;
  }

  const resolvedOut = path.resolve(args.outDir);
  fs.mkdirSync(resolvedOut, { recursive: true });

  const failed = [];
  let savedCount = 0;
  let nextIdx = 0;

  async function worker() {
    while (true) {
      const idx = nextIdx++;
      if (idx >= toDownload.length) return;
      const item = toDownload[idx];

      const destPath = path.resolve(resolvedOut, item.relPath);
      if (destPath !== resolvedOut && !destPath.startsWith(resolvedOut + path.sep)) {
        failed.push({ relPath: item.relPath, error: "Blocked path traversal" });
        continue;
      }

      const fileUrl =
        `https://api.vercel.com/v8/deployments/${encodeURIComponent(args.deploymentId)}` +
        `/files/${encodeURIComponent(item.uid)}${teamQuery}`;

      try {
        const payload = await fetchJsonWithRetry(fileUrl, token);
        const contentB64 = typeof payload?.data === "string" ? payload.data : null;
        if (contentB64 === null) {
          throw new Error("Unexpected response payload (missing base64 `data` field)");
        }
        const bytes = Buffer.from(contentB64, "base64");
        fs.mkdirSync(path.dirname(destPath), { recursive: true });
        fs.writeFileSync(destPath, bytes);
        savedCount++;
        if (savedCount % 50 === 0 || savedCount === toDownload.length) {
          console.log(`Progress: ${savedCount}/${toDownload.length} files saved...`);
        }
      } catch (err) {
        failed.push({
          relPath: item.relPath,
          uid: item.uid,
          error: err instanceof Error ? err.message : String(err),
        });
      }
    }
  }

  await Promise.all(
    Array.from({ length: Math.min(args.concurrency, Math.max(1, toDownload.length)) }, () => worker()),
  );

  const manifestPath = path.join(resolvedOut, "_vercel_recovery_manifest.json");
  fs.writeFileSync(
    manifestPath,
    JSON.stringify(
      {
        recoveredAt: new Date().toISOString(),
        deploymentId: args.deploymentId,
        teamId: args.teamId,
        savedCount,
        skipped,
        failed,
      },
      null,
      2,
    ),
    "utf8",
  );

  console.log(`\nFinished: ${savedCount} saved, ${skipped.length} skipped, ${failed.length} failed.`);
  console.log(`Manifest written to: ${manifestPath}`);
  console.log("Reminder: delete _vercel_recovery_manifest.json before committing, and revoke your temporary VERCEL_TOKEN.");

  if (failed.length > 0) {
    console.error("Failed files:");
    for (const f of failed) {
      console.error(`  - ${f.relPath}: ${f.error}`);
    }
    process.exit(1);
  }
}

run().catch((err) => {
  console.error("Recovery failed:", err instanceof Error ? err.message : err);
  process.exit(1);
});
