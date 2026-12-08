@echo off
setlocal
for /f "tokens=2 delims=:." %%x in ('chcp') do set _codepage=%%x
chcp 65001>nul
cd C:\Users\Felixs\Documents\Purple Network\Modding\Simple Cities\run
C:\Users\Felixs\.jdks\openjdk-21.0.2\bin\java.exe "@C:\Users\Felixs\Documents\Purple Network\Modding\Simple Cities\build\moddev\serverRunClasspath.txt" "@C:\Users\Felixs\Documents\Purple Network\Modding\Simple Cities\build\moddev\serverRunVmArgs.txt" "-Dfml.modFolders=simplecities%%%%C:\Users\Felixs\Documents\Purple Network\Modding\Simple Cities\build\classes\java\main;simplecities%%%%C:\Users\Felixs\Documents\Purple Network\Modding\Simple Cities\build\resources\main" net.neoforged.devlaunch.Main "@C:\Users\Felixs\Documents\Purple Network\Modding\Simple Cities\build\moddev\serverRunProgramArgs.txt"
if not ERRORLEVEL 0 (  echo Minecraft failed with exit code %ERRORLEVEL%  pause)
chcp %_codepage%>nul
endlocal