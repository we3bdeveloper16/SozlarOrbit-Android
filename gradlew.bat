@echo off
setlocal
cd /d "%~dp0"
java -jar "%~dp0gradle\wrapper\gradle-bootstrap.jar" %*
exit /b %ERRORLEVEL%
