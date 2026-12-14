#!/usr/bin/env bash
set -euo pipefail
ROOT="$(git rev-parse --show-toplevel)"
cd "$ROOT"
[ "$(git branch --show-current)" = stinknet-website ] || { echo 'Switch to stinknet-website first.'; exit 1; }
[ -z "$(git status --porcelain)" ] || { echo 'Commit source changes first.'; exit 1; }
node --check awareness/app.js
node --check awareness/config.js
git fetch origin gh-pages
DEPLOY_DIR="$(mktemp -d "${TMPDIR:-/tmp}/gp-awareness.XXXXXX")"
trap 'git worktree remove --force "$DEPLOY_DIR" >/dev/null 2>&1 || true' EXIT
git worktree add --detach "$DEPLOY_DIR" origin/gh-pages
# Copy only awareness/. Every other published path is preserved.
mkdir -p "$DEPLOY_DIR/awareness"
cp -R awareness/. "$DEPLOY_DIR/awareness/"
git rev-parse HEAD > "$DEPLOY_DIR/awareness/SOURCE_COMMIT.txt"
git -C "$DEPLOY_DIR" add awareness
if git -C "$DEPLOY_DIR" diff --cached --quiet; then echo 'Already published.'; exit 0; fi
git -C "$DEPLOY_DIR" commit -m 'Publish Stinknet Trail Quest awareness website'
git -C "$DEPLOY_DIR" push origin HEAD:gh-pages
