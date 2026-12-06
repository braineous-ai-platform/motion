#!/bin/sh
set -e
ROOT=$(CDPATH= cd -- "$(dirname "$0")" && pwd)
CONTAINER=${1:-superset-gate2b}
PKG=/app/.venv/lib/python3.10/site-packages/pymongosql
docker exec "$CONTAINER" rm -rf /tmp/pymongosql-pkg
docker cp "$ROOT/vendor/pymongosql" "$CONTAINER:/tmp/pymongosql-pkg"
docker exec "$CONTAINER" rm -rf "$PKG"
docker exec "$CONTAINER" cp -a /tmp/pymongosql-pkg "$PKG"
docker exec "$CONTAINER" sh -c "find '$PKG' -name '*.pyc' -delete; find '$PKG' -type d -name __pycache__ -exec rm -rf {} + || true"
docker exec "$CONTAINER" python -c 'import pymongosql, pymongosql.sql.builder as b; print(pymongosql.__version__); print(hasattr(b.ExecutionPlanBuilder, "_projection_from_single_mongo_project"))'
