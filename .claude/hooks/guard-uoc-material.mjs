#!/usr/bin/env node
// PreToolUse hook (Bash | PowerShell).
// Blocks any git command that would stage or commit UOC material: materials/, bank/uoc/ or PDFs.
// Exit code 2 blocks the tool call and shows stderr to Claude.
import { execFileSync } from "node:child_process";
import { readFileSync } from "node:fs";

const FORBIDDEN = /(^|[\s"'\/\\=])(materials[\/\\]|bank[\/\\]uoc([\/\\]|\b))|\.pdf\b/i;
const FORBIDDEN_PATH = /^(materials\/|bank\/uoc\/)|\.pdf$/i;

function block(reason) {
  process.stderr.write(
    `BLOCKED by guard-uoc-material: ${reason}\n` +
      "UOC material (materials/, bank/uoc/, *.pdf) must never be staged or committed. See CLAUDE.md.\n",
  );
  process.exit(2);
}

function git(args, cwd) {
  try {
    return execFileSync("git", args, { cwd, encoding: "utf8", stdio: ["ignore", "pipe", "ignore"] });
  } catch {
    return "";
  }
}

let payload;
try {
  payload = JSON.parse(readFileSync(0, "utf8"));
} catch {
  process.exit(0); // Not our business if the payload is unreadable.
}

const command = String(payload?.tool_input?.command ?? "");
const cwd = payload?.cwd || process.env.CLAUDE_PROJECT_DIR || process.cwd();

// Only git commands that change the index or history are inspected.
const gitWrite = /\bgit\b[^\n;&|]*\b(add|stage|commit|update-index|mv|stash|cherry-pick|merge|rebase|am|apply)\b/;
if (!gitWrite.test(command)) process.exit(0);

// 1. The command names a forbidden path explicitly (commit messages are not paths).
const withoutMessages = command.replace(/(-m|--message)(\s+|=)("[^"]*"|'[^']*')/g, "");
if (FORBIDDEN.test(withoutMessages)) block("the command references materials/, bank/uoc/ or a PDF.");

// 2. Forced adds bypass .gitignore.
if (/\bgit\b[^\n;&|]*\badd\b[^\n;&|]*(\s-f\b|\s--force\b|\s-[a-zA-Z]*f[a-zA-Z]*\b)/.test(command)) {
  block("'git add --force' would bypass .gitignore.");
}

// 3. Something forbidden is already staged or tracked.
const staged = git(["diff", "--cached", "--name-only"], cwd).split("\n").filter(Boolean);
const tracked = git(["ls-files"], cwd).split("\n").filter(Boolean);
const offending = [...staged, ...tracked].filter((p) => FORBIDDEN_PATH.test(p));
if (offending.length > 0) {
  block(`these paths are staged or tracked: ${[...new Set(offending)].join(", ")}`);
}

process.exit(0);
