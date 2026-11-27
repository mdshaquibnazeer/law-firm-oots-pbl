#!/bin/sh
# Compiles and runs the self-test suite.
set -e
sh build.sh
rm -rf out-test && mkdir out-test
javac --release 17 -cp out -d out-test test/SelfTest.java
java -cp out:out-test SelfTest
