#!/usr/bin/env bash
set -euo pipefail

RELEASE_TAG="${1:-}"
if [[ -z "$RELEASE_TAG" ]]; then
  echo "Release tag is required." >&2
  exit 1
fi

if [[ ! "$RELEASE_TAG" =~ ^v(0|[1-9][0-9]*)\.(0|[1-9][0-9]*)\.(0|[1-9][0-9]*)$ ]]; then
  echo "Expected a canonical vMAJOR.MINOR.PATCH release tag." >&2
  exit 1
fi

if ! git check-ref-format "refs/tags/$RELEASE_TAG"; then
  echo "Release tag is not a valid Git ref." >&2
  exit 1
fi

if ! git fetch --no-tags origin main:refs/remotes/origin/main; then
  echo "Could not fetch origin/main; refusing to validate the release source." >&2
  exit 1
fi

if ! RELEASE_COMMIT="$(git rev-parse --verify "refs/tags/$RELEASE_TAG^{commit}")"; then
  echo "Release tag does not resolve to a commit in this checkout." >&2
  exit 1
fi

if ! git merge-base --is-ancestor "$RELEASE_COMMIT" refs/remotes/origin/main; then
  echo "Release commit must already be reachable from main. Merge and review the source before tagging." >&2
  exit 1
fi

echo "Release source verified: $RELEASE_TAG is reachable from origin/main."
