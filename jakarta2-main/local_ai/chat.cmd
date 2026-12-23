@echo off
cd /d "%~dp0.."
setlocal
set HF_HUB_OFFLINE=1
.venv\Scripts\python.exe local_ai\offline_chat.py
if errorlevel 1 pause