@echo off
setlocal EnableExtensions EnableDelayedExpansion
cd /d "%~dp0"
title TraceDesk - Offline Campus Lost and Found

if not exist "src\main\java" (
    echo [ERROR] The TraceDesk source folder was not found.
    echo Keep run.bat, pom.xml, src, and lib together in the TraceDesk folder.
    pause
    exit /b 1
)

where java >nul 2>&1
if errorlevel 1 (
    echo [ERROR] Java was not found.
    echo Install JDK 17 or newer and add Java to PATH.
    pause
    exit /b 1
)

where javac >nul 2>&1
if errorlevel 1 (
    echo [ERROR] The Java compiler was not found.
    echo Install a full JDK 17 or newer, not only a JRE.
    pause
    exit /b 1
)

set "JAVA_MAJOR_NUMBER=0"
for /f "tokens=2" %%V in ('javac -version 2^>^&1') do set "JAVAC_VERSION=%%V"
for /f "tokens=1,2 delims=.-" %%A in ("!JAVAC_VERSION!") do (
    set "JAVA_MAJOR=%%A"
    if "%%A"=="1" set "JAVA_MAJOR=%%B"
)
set /a JAVA_MAJOR_NUMBER=!JAVA_MAJOR! 2>nul
if !JAVA_MAJOR_NUMBER! LSS 17 (
    echo [ERROR] JDK 17 or newer is required. Detected javac !JAVAC_VERSION!.
    pause
    exit /b 1
)

if not exist lib mkdir lib
set "BUILD_OK=0"

where mvn >nul 2>&1
if not errorlevel 1 (
    echo Building TraceDesk with Maven...
    if exist "target\tracedesk-deps" rmdir /s /q "target\tracedesk-deps"
    call mvn -q -DskipTests compile dependency:copy-dependencies -DoutputDirectory=target\tracedesk-deps
    if not errorlevel 1 (
        if exist "target\tracedesk-deps\*.jar" (
            del /q "lib\*.jar" >nul 2>&1
            copy /y "target\tracedesk-deps\*.jar" "lib\" >nul
            set "BUILD_OK=1"
        )
    ) else (
        echo Maven build failed. Trying the direct JDK fallback...
    )
) else (
    echo Maven was not found. Trying the direct JDK fallback...
)

if "!BUILD_OK!"=="0" (
    call :CheckLibraries
    if not "!LIBRARIES_OK!"=="1" (
        echo Required libraries are not cached. Downloading them from Maven Central...
        call :DownloadLibraries
        if errorlevel 1 (
            echo.
            echo [ERROR] The dependency download failed.
            echo Connect to the internet and try again, or install Apache Maven.
            pause
            exit /b 1
        )
        call :CheckLibraries
    )

    if not "!LIBRARIES_OK!"=="1" (
        echo.
        echo [ERROR] Required libraries are not available in the lib folder.
        echo Connect to the internet and run this file again, or install Apache Maven.
        pause
        exit /b 1
    )

    call :ValidateLibraries
    if errorlevel 1 (
        echo.
        echo [ERROR] A dependency JAR is incomplete or damaged.
        echo Delete the JAR files in lib and run this file again while online.
        pause
        exit /b 1
    )

    echo Compiling TraceDesk with the locally cached libraries...
    if exist "target\classes" rmdir /s /q "target\classes"
    mkdir "target\classes"
    > ".tracedesk-sources.txt" (
        for /r "src\main\java" %%F in (*.java) do (
            set "SOURCE_FILE=%%~fF"
            set "SOURCE_FILE=!SOURCE_FILE:\=/!"
            echo "!SOURCE_FILE!"
        )
    )
    javac --release 17 -encoding UTF-8 -cp "lib\*" -d "target\classes" @.tracedesk-sources.txt
    set "JAVAC_RESULT=!ERRORLEVEL!"
    del /q ".tracedesk-sources.txt" >nul 2>&1
    if not "!JAVAC_RESULT!"=="0" (
        echo.
        echo [ERROR] TraceDesk source compilation failed.
        pause
        exit /b 1
    )
    set "BUILD_OK=1"
)

echo Starting TraceDesk...
java -Dfile.encoding=UTF-8 -cp "target\classes;lib\*" com.tracedesk.Main
if errorlevel 1 (
    echo.
    echo [ERROR] TraceDesk stopped because of an unexpected error.
    pause
    exit /b 1
)

endlocal
exit /b 0

:CheckLibraries
set "HAVE_SQLITE=0"
set "HAVE_SLF4J_API=0"
set "HAVE_SLF4J_SIMPLE=0"
for %%F in ("lib\sqlite-jdbc-*.jar") do if exist "%%~F" set "HAVE_SQLITE=1"
for %%F in ("lib\slf4j-api-*.jar") do if exist "%%~F" set "HAVE_SLF4J_API=1"
for %%F in ("lib\slf4j-simple-*.jar") do if exist "%%~F" set "HAVE_SLF4J_SIMPLE=1"
if "!HAVE_SQLITE!!HAVE_SLF4J_API!!HAVE_SLF4J_SIMPLE!"=="111" (
    set "LIBRARIES_OK=1"
) else (
    set "LIBRARIES_OK=0"
)
exit /b 0

:DownloadLibraries
where powershell >nul 2>&1
if errorlevel 1 exit /b 1
powershell -NoProfile -ExecutionPolicy Bypass -Command "$ErrorActionPreference='Stop'; [Net.ServicePointManager]::SecurityProtocol=[Net.SecurityProtocolType]::Tls12; $files=@{'sqlite-jdbc-3.54.1.0.jar'='https://repo.maven.apache.org/maven2/org/xerial/sqlite-jdbc/3.54.1.0/sqlite-jdbc-3.54.1.0.jar'; 'slf4j-api-2.0.17.jar'='https://repo.maven.apache.org/maven2/org/slf4j/slf4j-api/2.0.17/slf4j-api-2.0.17.jar'; 'slf4j-simple-2.0.17.jar'='https://repo.maven.apache.org/maven2/org/slf4j/slf4j-simple/2.0.17/slf4j-simple-2.0.17.jar'}; $lib=Join-Path (Get-Location) 'lib'; New-Item -ItemType Directory -Force -Path $lib | Out-Null; foreach($entry in $files.GetEnumerator()){ $target=Join-Path $lib $entry.Key; if(-not (Test-Path $target)){ $partial=$target+'.part'; Remove-Item -Force -ErrorAction SilentlyContinue $partial; Invoke-WebRequest -UseBasicParsing -Uri $entry.Value -OutFile $partial; Move-Item -Force $partial $target } }"
exit /b !ERRORLEVEL!

:ValidateLibraries
where jar >nul 2>&1
if errorlevel 1 exit /b 0
for %%F in ("lib\sqlite-jdbc-*.jar" "lib\slf4j-api-*.jar" "lib\slf4j-simple-*.jar") do (
    if exist "%%~F" (
        jar tf "%%~F" >nul 2>&1
        if errorlevel 1 exit /b 1
    )
)
exit /b 0
