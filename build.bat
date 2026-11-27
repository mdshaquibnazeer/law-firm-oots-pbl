@echo off
if not exist out mkdir out
dir /s /b src\*.java > sources.txt
javac --release 17 -d out @sources.txt
del sources.txt
echo Built into ./out
