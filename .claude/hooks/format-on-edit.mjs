#!/usr/bin/env node
// PostToolUse hook (Edit | Write | MultiEdit).
// Java files -> Spotless (google-java-format) on that file only.
// Frontend files -> Prettier, once frontend/ has its node_modules.
// Never blocks: formatting problems are reported, and `./mvnw verify` enforces spotless:check.
import { spawnSync } from "node:child_process";
import { existsSync, readFileSync } from "node:fs";
import path from "node:path";

let payload;
try {
  payload = JSON.parse(readFileSync(0, "utf8"));
} catch {
  process.exit(0);
}

const file = payload?.tool_input?.file_path;
if (!file) process.exit(0);

const root = process.env.CLAUDE_PROJECT_DIR || payload?.cwd || process.cwd();
const isWindows = process.platform === "win32";
const escapeRegex = (s) => s.replace(/[.*+?^${}()|[\]\\]/g, "\\$&");

function run(cmd, args, cwd) {
  const r = spawnSync(cmd, args, { cwd, encoding: "utf8", shell: isWindows });
  if (r.status !== 0) {
    process.stderr.write(`format-on-edit: '${cmd} ${args.join(" ")}' failed\n${r.stdout ?? ""}${r.stderr ?? ""}\n`);
  }
}

if (file.endsWith(".java")) {
  const mvnw = path.join(root, isWindows ? "mvnw.cmd" : "mvnw");
  const absolute = path.resolve(root, file);
  // spotlessFiles is a regex matched against absolute paths.
  run(mvnw, ["-q", "spotless:apply", `-DspotlessFiles=${escapeRegex(absolute)}`], root);
} else if (/[\\/]frontend[\\/].*\.(ts|html|scss|css|json|md)$/.test(file)) {
  const frontend = path.join(root, "frontend");
  if (existsSync(path.join(frontend, "node_modules"))) {
    run("npx", ["--no-install", "prettier", "--write", path.resolve(root, file)], frontend);
  }
}

process.exit(0);
