#!/usr/bin/env bash
# Compiles and runs the Chain of Responsibility POC with the JDK only.
#
#   ./run.sh          demo only
#   ./run.sh --test   demo followed by the self-tests
#
# Requires JDK 17 or newer on PATH.

set -euo pipefail

cd "$(dirname "$0")"

rm -rf out
mkdir -p out

find src -name '*.java' > out/sources.txt
echo "Compiling $(wc -l < out/sources.txt) source files with $(command -v javac)"
javac -encoding UTF-8 -d out @out/sources.txt

echo
java -cp out com.ne2301.designpattern.chain.App

if [[ "${1:-}" == "--test" ]]; then
  echo
  java -cp out com.ne2301.designpattern.chain.SelfTest
fi
