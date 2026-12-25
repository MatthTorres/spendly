@echo off
cd /d C:\Users\juanc\FinanzasApp
set JAVA_HOME=C:\Users\juanc\FinanzasApp\jdk-17.0.21.1+2
C:\Users\juanc\FinanzasApp\gradle-8.5\bin\gradle.bat test assembleRelease --no-daemon > release_build.log 2>&1
