#!/bin/sh
set -e
ROOT=$(CDPATH= cd -- "$(dirname "$0")" && pwd)
CONTAINER=${1:-superset-gate2b}
docker cp "$ROOT/vendor/pymongosql" "$CONTAINER:/tmp/pymongosql-pkg"
docker exec "$CONTAINER" sh -c 'rm -rf /app/.venv/lib/python3.10/site-packages/pymongosql && cp -a /tmp/pymongosql-pkg /app/.venv/lib/python3.10/site-packages/pymongosql'
docker exec "$CONTAINER" python -c "import pymongosql; print(pymongosql.__version__)"
