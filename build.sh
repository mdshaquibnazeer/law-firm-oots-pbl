#!/bin/sh
# Compiles the application into ./out (needs JDK 17 or newer).
set -e
rm -rf out && mkdir out
javac --release 17 -d out $(find src -name '*.java')
echo "Built into ./out"
