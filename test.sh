#!/usr/bin/env bash
# Run the engine checks. Exits non-zero when a check fails.
set -euo pipefail
cd "$(dirname "$0")"
[[ -d out ]] || ./build.sh
exec java -Dfile.encoding=UTF-8 -cp out wordle.Tests
