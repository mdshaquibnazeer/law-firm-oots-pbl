#!/bin/sh
# Starts the application. Optional argument: data folder (default ./data).
[ -d out ] || sh build.sh
exec java -cp out com.lawfirm.Main "$@"
