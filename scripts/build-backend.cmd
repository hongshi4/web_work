@echo off
setlocal
set "JAVA_HOME=C:\Program Files\Eclipse Adoptium\jdk-17.0.18.8-hotspot"
set "PATH=%JAVA_HOME%\bin;E:\jh\Maven\apache-maven-3.9.15\bin;%PATH%"
cd /d "%~dp0..\backend"
mvn.cmd -DskipTests package
