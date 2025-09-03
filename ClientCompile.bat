@echo off
setlocal enabledelayedexpansion

set CLASSPATH=.\sqlite-jdbc-3.43.0.0.jar;.\bin
set SOURCEPATH=.\src
set OUTPUTDIR=.\bin

echo Compiling Java files...
javac -cp "%CLASSPATH%" -d "%OUTPUTDIR%" %SOURCEPATH%\pt\isec\aar\pd\client\*.java %SOURCEPATH%\pt\isec\aar\pd\client\communication\*.java %SOURCEPATH%\pt\isec\aar\pd\client\data\*.java %SOURCEPATH%\pt\isec\aar\pd\client\ui\text\*.java %SOURCEPATH%\pt\isec\aar\pd\client\utils\*.java

if %errorlevel% neq 0 (
    echo Error compiling client
    pause
    exit /b
)

echo Running ClientMain...
java -cp "%CLASSPATH%;%OUTPUTDIR%" pt.isec.aar.pd.Client.ClientMain localhost 5000

echo Done.
pause