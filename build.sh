#!/usr/bin/env bash
# Compile the engine and the terminal player into out/.
set -euo pipefail
cd "$(dirname "$0")"
rm -rf out && mkdir -p out
javac -encoding UTF-8 -d out src/wordle/*.java
echo "built to out/"
