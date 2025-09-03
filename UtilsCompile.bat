@echo off
setlocal enabledelayedexpansion

set CLASSPATH=.\sqlite-jdbc-3.43.0.0.jar;.\bin
set SOURCEPATH=.\src
set OUTPUTDIR=.\bin

echo Compiling Java files...
javac -cp "%CLASSPATH%" -d "%OUTPUTDIR%" %SOURCEPATH%\pt\isec\aar\pd\utils\*.java

if %errorlevel% neq 0 (
    echo Error compiling utils
    pause
    exit /b
)

echo Done.
pause