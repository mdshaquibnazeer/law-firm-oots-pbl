#!/bin/sh
# Starts the local web interface on http://localhost:8080
[ -d out ] || sh build.sh
echo "Starting local web server on http://localhost:8080 ..."
exec java -cp out com.lawfirm.web.WebMain "$@"
