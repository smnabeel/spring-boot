@echo off
SETLOCAL ENABLEDELAYEDEXPANSION
SET SCRIPT_DIR=%~dp0
SET WRAPPER_DIR=%SCRIPT_DIR%.mvn\wrapper
SET WRAPPER_JAR=%WRAPPER_DIR%\maven-wrapper.jar

IF NOT EXIST "%WRAPPER_JAR%" (
  echo maven-wrapper.jar not found, attempting to download...
  IF EXIST "%WRAPPER_DIR%\maven-wrapper.properties" (
    for /f "usebackq tokens=1,* delims==" %%A in ("%WRAPPER_DIR%\maven-wrapper.properties") do (
      if "%%A"=="wrapperUrl" set "WRAPPER_URL=%%B"
    )
  )
  if not defined WRAPPER_URL set "WRAPPER_URL=https://repo.maven.apache.org/maven2/io/takari/maven-wrapper/0.5.6/maven-wrapper-0.5.6.jar"
  if not exist "%WRAPPER_DIR%" mkdir "%WRAPPER_DIR%"

  REM try curl if available
  where curl >nul 2>&1
  if %ERRORLEVEL%==0 (
    echo Attempting download with curl...
    curl -fsSL "%WRAPPER_URL%" -o "%WRAPPER_JAR%"
    if exist "%WRAPPER_JAR%" goto WRAPPER_DL_OK
  )

  REM try PowerShell Invoke-WebRequest
  echo Attempting download with PowerShell Invoke-WebRequest...
  powershell -Command "try{ Invoke-WebRequest -Uri '%WRAPPER_URL%' -OutFile '%WRAPPER_JAR%' -UseBasicParsing; exit 0 } catch { exit 1 }"
  if exist "%WRAPPER_JAR%" goto WRAPPER_DL_OK

  REM try PowerShell .NET WebClient
  echo Attempting download with PowerShell WebClient...
  powershell -Command "try{ $wc=New-Object System.Net.WebClient; $wc.DownloadFile('%WRAPPER_URL%','%WRAPPER_JAR%'); exit 0 } catch { exit 1 }"
  if exist "%WRAPPER_JAR%" goto WRAPPER_DL_OK

  REM try certutil
  echo Attempting download with certutil...
  certutil -urlcache -split -f "%WRAPPER_URL%" "%WRAPPER_JAR%" >nul 2>&1
  if exist "%WRAPPER_JAR%" goto WRAPPER_DL_OK

  echo Failed to download maven-wrapper.jar
  exit /b 1
)

:WRAPPER_DL_OK

java -jar "%WRAPPER_JAR%" %*
