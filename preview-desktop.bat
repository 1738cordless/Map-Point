@echo off
echo Starting Map Point Desktop Preview on http://localhost:4173 ...
start "" "http://localhost:4173"
"D:\Node\node.exe" "%~dp0desktop-preview\server.js"
