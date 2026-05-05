@echo off
setlocal
set "JAVA_HOME=C:\Program Files\Eclipse Adoptium\jdk-17.0.18.8-hotspot"
set "PATH=%JAVA_HOME%\bin;E:\jh\Maven\apache-maven-3.9.15\bin;%PATH%"
if "%DB_HOST%"=="" set "DB_HOST=localhost"
if "%DB_PORT%"=="" set "DB_PORT=3306"
if "%DB_NAME%"=="" set "DB_NAME=dafuweng_crm"
if "%DB_USER%"=="" set "DB_USER=dafuweng"
if "%DB_PASSWORD%"=="" set "DB_PASSWORD=Dafuweng@123456"
set "SPRING_PROFILES_ACTIVE=mysql"
cd /d "%~dp0..\backend"
mvn.cmd spring-boot:run
