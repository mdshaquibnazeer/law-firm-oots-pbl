@echo off
if not exist out (
    call build.bat
)
if not exist out-test mkdir out-test
javac --release 17 -cp out -d out-test test\SelfTest.java
java -cp "out;out-test" SelfTest
