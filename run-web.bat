@echo off
if not exist out (
    call build.bat
)
echo Starting local web server on http://localhost:8080 ...
java -cp out com.lawfirm.web.WebMain %*
