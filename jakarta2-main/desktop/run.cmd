@echo off
cd /d "%~dp0.."
setlocal
set "repo=%USERPROFILE%\.m2\repository\com\fasterxml\jackson\core"
set "cp=target\desktop"
for %%i in (jackson-core jackson-databind jackson-annotations) do call set "cp=%%cp%%;%repo%\%%i\2.19.2\%%i-2.19.2.jar"
if not exist target\desktop mkdir target\desktop
javac -encoding UTF-8 -cp "%cp%" -d target\desktop src\main\java\chat\Conversation.java desktop\DesktopChat.java || exit /b 1
if /i "%~1"=="build" exit /b 0
java -cp "%cp%" DesktopChat
