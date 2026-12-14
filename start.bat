@echo off
rem Starts the backend and the frontend in two separate windows.
rem Before the first run complete steps 1-3 from INSTALL.md.

cd /d "%~dp0"

where java >nul 2>nul
if errorlevel 1 (
    echo Java not found. Install JDK 17 or newer, see INSTALL.md, step 1.
    pause
    exit /b 1
)

where npm >nul 2>nul
if errorlevel 1 (
    echo Node.js not found. Install it, see INSTALL.md, step 1.
    pause
    exit /b 1
)

if not exist ".env" (
    echo File .env with the PostgreSQL password not found, see INSTALL.md, step 3.
    pause
    exit /b 1
)

start "Repetitio - server" /d "%~dp0backend" cmd /k mvnw.cmd spring-boot:run
start "Repetitio - client" /d "%~dp0frontend" cmd /k "(if not exist node_modules npm install) && npm run dev"

echo Two windows have been opened: server and client. Keep them open while you use the app.
echo When the server window shows "Started RepetitioApplication",
echo open http://localhost:5173 in your browser.
echo.
echo The first start takes several minutes: libraries are being downloaded.
pause
