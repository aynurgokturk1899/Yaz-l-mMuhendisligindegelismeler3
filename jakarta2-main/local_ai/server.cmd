@echo off
setlocal
cd /d "%~dp0.."
set HF_HUB_OFFLINE=1
echo Model yukleniyor...
.venv\Scripts\python.exe local_ai\server.py %*
if errorlevel 1 pause
