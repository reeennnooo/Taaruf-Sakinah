#!/usr/bin/env bash
set -euo pipefail

export PATH="/usr/local/cpanel/3rdparty/bin:/usr/local/bin:/usr/bin:/bin:${PATH:-}"

REPO_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
ACCOUNT_HOME="${HOME:-$(cd "${REPO_DIR}/../.." 2>/dev/null && pwd || echo /home/cph3vtb8882)}"
DEPLOY_DIR="${SAKINAH_DEPLOY_DIR:-${ACCOUNT_HOME}/public_html/sakinah-api}"
HEALTH_URL="${SAKINAH_HEALTH_URL:-https://tokobukusahabatnabi.web-id.id/sakinah-api/health}"

SRC_INDEX="${REPO_DIR}/cpanel-backend/public/index.php"
SRC_HTACCESS="${REPO_DIR}/cpanel-backend/public/.htaccess"

if [ ! -f "${SRC_INDEX}" ]; then
  echo "ERROR: ${SRC_INDEX} tidak ditemukan." >&2
  exit 1
fi

# Validasi sintaks PHP sebelum menimpa API produksi
PHP_BIN=""
for candidate in /usr/local/bin/ea-php83 /usr/local/bin/ea-php82 /usr/local/bin/ea-php81 /usr/local/bin/php /usr/bin/php; do
  if [ -x "${candidate}" ]; then
    PHP_BIN="${candidate}"
    break
  fi
done

if [ -n "${PHP_BIN}" ]; then
  "${PHP_BIN}" -l "${SRC_INDEX}"
fi

mkdir -p "${DEPLOY_DIR}"

# Deploy atomik agar tidak pernah ada file setengah-tulis saat ada request masuk
TMP_INDEX="${DEPLOY_DIR}/.index.php.deploy.$$"
cp -f "${SRC_INDEX}" "${TMP_INDEX}"
chmod 644 "${TMP_INDEX}"
mv -f "${TMP_INDEX}" "${DEPLOY_DIR}/index.php"

if [ -f "${SRC_HTACCESS}" ]; then
  TMP_HT="${DEPLOY_DIR}/.htaccess.deploy.$$"
  cp -f "${SRC_HTACCESS}" "${TMP_HT}"
  chmod 644 "${TMP_HT}"
  mv -f "${TMP_HT}" "${DEPLOY_DIR}/.htaccess"
fi

# Deploy halaman legal Google Play Store (Kebijakan Privasi, Hapus Akun, Standar Keamanan Anak)
LEGAL_SRC_DIR="${REPO_DIR}/cpanel-backend/legal-pages"
LEGAL_DEPLOY_DIR="${SAKINAH_LEGAL_DEPLOY_DIR:-${ACCOUNT_HOME}/public_html/sakinah-legal}"
if [ -d "${LEGAL_SRC_DIR}" ]; then
  mkdir -p "${LEGAL_DEPLOY_DIR}"
  for page in "${LEGAL_SRC_DIR}"/*.html; do
    [ -f "${page}" ] || continue
    base="$(basename "${page}")"
    tmp="${LEGAL_DEPLOY_DIR}/.${base}.deploy.$$"
    cp -f "${page}" "${tmp}"
    chmod 644 "${tmp}"
    mv -f "${tmp}" "${LEGAL_DEPLOY_DIR}/${base}"
  done
  echo "Deploy halaman legal selesai ke ${LEGAL_DEPLOY_DIR}"
fi

# Picu endpoint /health agar auto-migrasi database langsung berjalan
if command -v curl >/dev/null 2>&1; then
  curl -fsS --max-time 20 "${HEALTH_URL}" >/dev/null || true
fi

echo "Deploy Sakinah API selesai ke ${DEPLOY_DIR}"
