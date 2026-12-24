#!/usr/bin/env bash
set -euo pipefail

export PATH="/usr/local/cpanel/3rdparty/bin:/usr/local/bin:/usr/bin:/bin:${PATH:-}"

REPO_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
LOCK_DIR="${TMPDIR:-/tmp}/sakinah-cpanel-sync-$(id -u).lock"

# Bersihkan lock lama (>10 menit) jika proses sebelumnya terhenti mendadak
if [ -d "${LOCK_DIR}" ] && find "${LOCK_DIR}" -maxdepth 0 -mmin +10 2>/dev/null | grep -q .; then
  rmdir "${LOCK_DIR}" 2>/dev/null || true
fi

if ! mkdir "${LOCK_DIR}" 2>/dev/null; then
  exit 0
fi
trap 'rmdir "${LOCK_DIR}" 2>/dev/null || true' EXIT

cd "${REPO_DIR}"

# Tarik metadata terbaru branch main dari GitHub
git fetch -q origin main

LOCAL_SHA="$(git rev-parse HEAD)"
REMOTE_SHA="$(git rev-parse origin/main)"

if [ "${LOCAL_SHA}" = "${REMOTE_SHA}" ]; then
  exit 0
fi

# Perbarui lewat cPanel UAPI agar status Git Version Control di dashboard selalu sinkron
if command -v uapi >/dev/null 2>&1; then
  uapi VersionControl update "repository_root=${REPO_DIR}" branch=main >/dev/null 2>&1 || git pull --ff-only -q origin main
  uapi VersionControlDeployment create "repository_root=${REPO_DIR}" >/dev/null 2>&1 || /bin/bash "${REPO_DIR}/cpanel-backend/deploy-cpanel.sh"
else
  git pull --ff-only -q origin main
  /bin/bash "${REPO_DIR}/cpanel-backend/deploy-cpanel.sh"
fi
