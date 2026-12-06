@echo off
REM Starts Lost & Found AI in demo mode (H2 database, no MySQL needed).
REM Then open http://localhost:8080 in your browser.
cd /d "%~dp0"
mvn spring-boot:run "-Dspring-boot.run.profiles=h2"
pause
