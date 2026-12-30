#!/usr/bin/env bash
# Play today's word (or the date you pass), using the compiled classes in out/.
set -euo pipefail
cd "$(dirname "$0")"
[[ -d out ]] || ./build.sh
exec java -Dfile.encoding=UTF-8 -cp out wordle.Main "$@"
