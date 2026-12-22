#!/usr/bin/env bash
# Verificación única, igual en local y en CI: tests (ArchUnit + Testcontainers) y secretos.
set -euo pipefail
cd "$(dirname "$0")/.."

echo "▶ frontend"
(
  cd frontend
  npm ci
  npm run check:api
  npm run typecheck
  npm run check:arch
  npm test
  npm run build
)

echo "▶ mvn verify"
./mvnw -B verify

PATH="$PATH:$HOME/.local/bin"
if ! command -v gitleaks >/dev/null; then
  echo "Falta gitleaks: ver la skill secure-repo" >&2
  exit 1
fi
echo "▶ gitleaks"
gitleaks git . --no-banner --redact --log-level error -c .gitleaks.toml

echo "✓ check en verde"
