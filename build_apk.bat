@echo off
chcp 65001 >nul
setlocal
cd /d "%~dp0"

echo ========================================================
echo   ShieldLock - Build Debug APK on Windows PC
echo ========================================================
echo.

:: 1. Locate Java (prefer JAVA_HOME, then Android Studio JBR/JRE, then PATH)
set "JAVA_EXE="
if defined JAVA_HOME (
    if exist "%JAVA_HOME%\bin\java.exe" set "JAVA_EXE=%JAVA_HOME%\bin\java.exe"
)
if not defined JAVA_EXE (
    if exist "C:\Program Files\Android\Android Studio\jbr\bin\java.exe" (
        set "JAVA_HOME=C:\Program Files\Android\Android Studio\jbr"
        set "JAVA_EXE=%JAVA_HOME%\bin\java.exe"
    )
)
if not defined JAVA_EXE (
    if exist "C:\Program Files\Android\Android Studio\jre\bin\java.exe" (
        set "JAVA_HOME=C:\Program Files\Android\Android Studio\jre"
        set "JAVA_EXE=%JAVA_HOME%\bin\java.exe"
    )
)
if not defined JAVA_EXE (
    where java >nul 2>nul
    if not errorlevel 1 (
        for /f "delims=" %%i in ('where java') do if not defined JAVA_EXE set "JAVA_EXE=%%i"
    )
)
if not defined JAVA_EXE (
    echo [ERROR] Java / JDK not found.
    echo Please install Android Studio or JDK 17+ and set JAVA_HOME.
    pause
    exit /b 1
)
echo [OK] Java: "%JAVA_EXE%"

:: 2. Locate Android SDK (prefer ANDROID_SDK_ROOT / ANDROID_HOME, then default path)
if not defined ANDROID_SDK_ROOT (
    if defined ANDROID_HOME (
        set "ANDROID_SDK_ROOT=%ANDROID_HOME%"
    ) else if exist "%LOCALAPPDATA%\Android\Sdk" (
        set "ANDROID_SDK_ROOT=%LOCALAPPDATA%\Android\Sdk"
    )
)
if not defined ANDROID_SDK_ROOT (
    echo [ERROR] Android SDK not found.
    echo Please install Android Studio or set ANDROID_SDK_ROOT.
    pause
    exit /b 1
)
if not defined ANDROID_HOME set "ANDROID_HOME=%ANDROID_SDK_ROOT%"
echo [OK] Android SDK: "%ANDROID_SDK_ROOT%"

:: 3. Ensure debug.keystore exists locally (decode base64, copy default, or generate via keytool)
if exist "debug.keystore" goto :KEYSTORE_READY

if exist "debug.keystore.base64" (
    echo [..] Decoding debug.keystore from debug.keystore.base64...
    certutil -decode -f "debug.keystore.base64" "debug.keystore" >nul
    if errorlevel 1 (
        echo [ERROR] Failed to decode debug.keystore.base64.
        pause
        exit /b 1
    )
    echo [OK] Created debug.keystore from base64.
    goto :KEYSTORE_READY
)

if exist "%USERPROFILE%\.android\debug.keystore" (
    echo [..] Copying default Android debug.keystore...
    copy /y "%USERPROFILE%\.android\debug.keystore" "debug.keystore" >nul
    echo [OK] Copied debug.keystore.
    goto :KEYSTORE_READY
)

echo [..] debug.keystore not found. Generating a new local debug keystore...
set "KEYTOOL_EXE="
for %%I in ("%JAVA_EXE%") do set "KEYTOOL_EXE=%%~dpIkeytool.exe"
if not exist "%KEYTOOL_EXE%" set "KEYTOOL_EXE=keytool"
"%KEYTOOL_EXE%" -genkeypair -v -keystore "debug.keystore" -storepass android -alias androiddebugkey -keypass android -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=Android Debug,O=Android,C=US"
if errorlevel 1 (
    echo [ERROR] Failed to generate debug.keystore using keytool.
    pause
    exit /b 1
)
echo [OK] Generated new local debug.keystore.

:KEYSTORE_READY
:: 4. Locate Gradle or automatically download Gradle 9.3.1 into .gradle-local
echo.
echo [..] Checking Gradle...

set "GRADLE_VER=9.3.1"
set "GRADLE_CMD="
set "USE_WRAPPER_JAR=0"
set "GRADLE_LOCAL=%~dp0.gradle-local"
set "GRADLE_ZIP=%GRADLE_LOCAL%\gradle-%GRADLE_VER%-bin.zip"
set "GRADLE_URL=https://services.gradle.org/distributions/gradle-%GRADLE_VER%-bin.zip"
set "GRADLE_LOCAL_BIN=%GRADLE_LOCAL%\gradle-%GRADLE_VER%\bin\gradle.bat"

if exist "gradlew.bat" (
    set "GRADLE_CMD=gradlew.bat"
    echo [OK] Using gradlew.bat.
    goto :RUN_BUILD
)
if exist "gradle\wrapper\gradle-wrapper.jar" (
    set "USE_WRAPPER_JAR=1"
    echo [OK] Using gradle-wrapper.jar.
    goto :RUN_BUILD
)
where gradle >nul 2>nul
if not errorlevel 1 (
    set "GRADLE_CMD=gradle"
    echo [OK] Using system Gradle.
    goto :RUN_BUILD
)
if exist "%GRADLE_LOCAL_BIN%" (
    set "GRADLE_CMD=%GRADLE_LOCAL_BIN%"
    echo [OK] Using cached Gradle %GRADLE_VER% from .gradle-local.
    goto :RUN_BUILD
)

echo [..] Gradle not found. Downloading Gradle %GRADLE_VER%...
if not exist "%GRADLE_LOCAL%" mkdir "%GRADLE_LOCAL%"

powershell -NoProfile -ExecutionPolicy Bypass -Command "[Net.ServicePointManager]::SecurityProtocol = [Net.SecurityProtocolType]::Tls12; $ProgressPreference = 'SilentlyContinue'; Invoke-WebRequest -Uri '%GRADLE_URL%' -OutFile '%GRADLE_ZIP%'"
if errorlevel 1 (
    echo [ERROR] Failed to download Gradle %GRADLE_VER%. Please check your internet connection.
    pause
    exit /b 1
)

echo [..] Extracting Gradle %GRADLE_VER%...
powershell -NoProfile -ExecutionPolicy Bypass -Command "Expand-Archive -Path '%GRADLE_ZIP%' -DestinationPath '%GRADLE_LOCAL%' -Force"
if errorlevel 1 (
    echo [ERROR] Failed to extract Gradle archive.
    pause
    exit /b 1
)

del /q "%GRADLE_ZIP%" >nul 2>nul
if not exist "%GRADLE_LOCAL_BIN%" (
    echo [ERROR] Extraction finished, but gradle.bat was not found.
    pause
    exit /b 1
)
set "GRADLE_CMD=%GRADLE_LOCAL_BIN%"
echo [OK] Gradle %GRADLE_VER% downloaded and extracted successfully.

:RUN_BUILD
:: 5. Build Debug APK
echo.
echo [..] Building Debug APK (the first build may take a few minutes to download dependencies)...
echo.

if "%USE_WRAPPER_JAR%"=="1" (
    "%JAVA_EXE%" "-Dorg.gradle.appname=gradlew" -classpath "%~dp0gradle\wrapper\gradle-wrapper.jar" org.gradle.wrapper.GradleWrapperMain :app:assembleDebug
) else (
    call "%GRADLE_CMD%" :app:assembleDebug
)

if errorlevel 1 (
    echo.
    echo [ERROR] Build failed. Please review the error log above.
    pause
    exit /b 1
)

set "APK_PATH=%~dp0app\build\outputs\apk\debug\app-debug.apk"
if not exist "%APK_PATH%" (
    echo [ERROR] Build completed, but APK was not found at: %APK_PATH%
    pause
    exit /b 1
)

copy /y "%APK_PATH%" "%~dp0ShieldLock-debug.apk" >nul
echo.
echo ========================================================
echo   BUILD SUCCESSFUL!
echo   APK File: %~dp0ShieldLock-debug.apk
echo ========================================================
echo.

:: 6. Optional direct install via ADB if a device is connected over USB
set "ADB_EXE=%ANDROID_SDK_ROOT%\platform-tools\adb.exe"
if exist "%ADB_EXE%" (
    set /p INSTALL_NOW="Install APK directly to a USB-connected phone via ADB? (Y/N): "
    if /i "%INSTALL_NOW%"=="Y" (
        echo [..] Checking connected devices...
        "%ADB_EXE%" devices
        "%ADB_EXE%" install -r "%~dp0ShieldLock-debug.apk"
        if errorlevel 1 (
            echo [WARNING] ADB install failed. Verify USB Debugging is enabled or copy ShieldLock-debug.apk manually.
        ) else (
            echo [OK] ShieldLock installed successfully!
        )
    )
)

echo.
pause
endlocal
