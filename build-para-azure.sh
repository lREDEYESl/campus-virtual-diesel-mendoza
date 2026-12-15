#!/usr/bin/env bash
set -euo pipefail

raiz="$(cd "$(dirname "$0")" && pwd)"
cd "$raiz"

cd frontend
npm install
npm run build
cd "$raiz"

rm -rf src/main/resources/static
mkdir -p src/main/resources/static
cp -a frontend/dist/. src/main/resources/static/

test -f src/main/resources/static/logo-diesel-mendoza.png
if [[ ! -f src/main/resources/logo-diesel-mendoza.png ]]; then
  cp frontend/public/logo-diesel-mendoza.png src/main/resources/logo-diesel-mendoza.png
fi
test -f src/main/resources/logo-diesel-mendoza.png

mvn clean package -DskipTests
