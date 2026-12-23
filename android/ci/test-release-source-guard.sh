#!/usr/bin/env bash
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
VERIFY_SCRIPT="$SCRIPT_DIR/verify-release-source.sh"
TMP_ROOT="$(mktemp -d)"
trap 'rm -rf "$TMP_ROOT"' EXIT

BARE="$TMP_ROOT/origin.git"
SEED="$TMP_ROOT/seed"
WORK="$TMP_ROOT/work"

git init --bare "$BARE" >/dev/null
git init -b main "$SEED" >/dev/null
git -C "$SEED" config user.name "Release Guard Test"
git -C "$SEED" config user.email "release-guard@example.test"

printf 'main release fixture\n' > "$SEED/README.md"
git -C "$SEED" add README.md
git -C "$SEED" commit -m "main release fixture" >/dev/null
git -C "$SEED" remote add origin "$BARE"
git -C "$SEED" push -u origin main >/dev/null
git --git-dir="$BARE" symbolic-ref HEAD refs/heads/main

git -C "$SEED" tag v1.0.0
git -C "$SEED" push origin refs/tags/v1.0.0 >/dev/null
git clone "$BARE" "$WORK" >/dev/null 2>&1

(
  cd "$WORK"
  bash "$VERIFY_SCRIPT" v1.0.0
)

git -C "$SEED" switch -c unmerged-release >/dev/null
printf 'unmerged release fixture\n' >> "$SEED/README.md"
git -C "$SEED" commit -am "unmerged release fixture" >/dev/null
git -C "$SEED" tag v1.1.0
git -C "$SEED" push origin refs/tags/v1.1.0 >/dev/null
git -C "$WORK" fetch origin refs/tags/v1.1.0:refs/tags/v1.1.0 >/dev/null

if (cd "$WORK" && bash "$VERIFY_SCRIPT" v1.1.0 >/dev/null 2>&1); then
  echo "Guard accepted a release tag from an unmerged branch." >&2
  exit 1
fi

if (cd "$WORK" && bash "$VERIFY_SCRIPT" latest >/dev/null 2>&1); then
  echo "Guard accepted a non-semantic release tag." >&2
  exit 1
fi

FEATURE_SHA="$(git -C "$SEED" rev-parse HEAD)"
if (cd "$WORK" && bash "$VERIFY_SCRIPT" "$FEATURE_SHA" >/dev/null 2>&1); then
  echo "Guard accepted a raw commit SHA as a release tag." >&2
  exit 1
fi

echo "Release source guard tests passed (merged tag accepted; unmerged tag, invalid tag and raw SHA rejected)."
