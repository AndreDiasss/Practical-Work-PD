@echo off
setlocal enabledelayedexpansion

set CLASSPATH=%cd%\sqlite-jdbc-3.43.0.0.jar;.\bin
set SOURCEPATH=.\src
set OUTPUTDIR=.\bin

echo Compiling Java files...
javac -cp "%CLASSPATH%" -d "%OUTPUTDIR%" %SOURCEPATH%\pt\isec\aar\pd\Server\*.java %SOURCEPATH%\pt\isec\aar\pd\Server\model\*.java %SOURCEPATH%\pt\isec\aar\pd\Server\model\jdbc\*.java %SOURCEPATH%\pt\isec\aar\pd\Server\model\data\*.java %SOURCEPATH%\pt\isec\aar\pd\Server\threads\*.java %SOURCEPATH%\pt\isec\aar\pd\utils\*.java

if %errorlevel% neq 0 (
    echo Error compiling server
    pause
    exit /b
)

echo Running ServerMainBackup...
java -cp "%CLASSPATH%;%OUTPUTDIR%" pt.isec.aar.pd.Server.ServerMainBackup "DATABASE/Backup"

echo Done.
pause