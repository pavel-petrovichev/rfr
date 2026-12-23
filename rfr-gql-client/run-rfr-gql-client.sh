#!/usr/bin/env bash
# Запуск фронтенда rfr-gql-client (Vite) на Node 22.
set -euo pipefail

# Node 22 из отдельной папки — добавляем в начало PATH.
NODE22_HOME="${NODE22_HOME:-$HOME/node/node22/bin}"
if [[ -x "$NODE22_HOME/node" ]]; then
    export PATH="$NODE22_HOME:$PATH"
    hash -r
else
    echo "Не найден node по пути: $NODE22_HOME/node" >&2
    exit 1
fi

# Каталог проекта = папка, где лежит этот скрипт.
PROJECT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
cd "$PROJECT_DIR"

echo "node: $(node --version), npm: $(npm --version)"

# Ставим зависимости, если их ещё нет.
if [[ ! -d node_modules ]]; then
    echo "Зависимости не установлены — выполняю npm ci..."
    npm ci
fi

echo "Запуск dev-сервера на http://localhost:3001"
exec npm run dev
