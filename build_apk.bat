@echo off
chcp 65001 >nul
setlocal
cd /d "%~dp0"

echo ========================================================
echo   ShieldLock - Tu dong build file APK (Debug) tren PC
echo ========================================================
echo.

:: 1. Tim Java (uu tien JAVA_HOME, sau do JBR cua Android Studio, cuoi cung PATH)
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
    echo [LOI] Khong tim thay Java / JDK.
    echo Hay cai Android Studio hoac JDK 17+ va dat bien moi truong JAVA_HOME.
    pause
    exit /b 1
)
echo [OK] Java: "%JAVA_EXE%"

:: 2. Tim Android SDK (uu tien ANDROID_SDK_ROOT / ANDROID_HOME, sau do thu muc mac dinh)
if not defined ANDROID_SDK_ROOT (
    if defined ANDROID_HOME (
        set "ANDROID_SDK_ROOT=%ANDROID_HOME%"
    ) else if exist "%LOCALAPPDATA%\Android\Sdk" (
        set "ANDROID_SDK_ROOT=%LOCALAPPDATA%\Android\Sdk"
    )
)
if not defined ANDROID_SDK_ROOT (
    echo [LOI] Khong tim thay Android SDK.
    echo Hay cai Android Studio hoac dat bien moi truong ANDROID_SDK_ROOT.
    pause
    exit /b 1
)
if not defined ANDROID_HOME set "ANDROID_HOME=%ANDROID_SDK_ROOT%"
echo [OK] Android SDK: "%ANDROID_SDK_ROOT%"

:: 3. Tu dong tao/copy debug.keystore neu chua co tren PC
if not exist "debug.keystore" (
    if exist "debug.keystore.base64" (
        echo [..] Dang khoi tao debug.keystore tu debug.keystore.base64...
        certutil -decode -f "debug.keystore.base64" "debug.keystore" >nul
        if errorlevel 1 (
            echo [LOI] Khong giai ma duoc debug.keystore.base64.
            pause
            exit /b 1
        )
        echo [OK] Da tao debug.keystore tu file base64.
    ) else if exist "%USERPROFILE%\.android\debug.keystore" (
        echo [..] Dang copy debug.keystore mac dinh cua Android...
        copy /y "%USERPROFILE%\.android\debug.keystore" "debug.keystore" >nul
        echo [OK] Da copy debug.keystore.
    ) else (
        echo [..] Chua co debug.keystore, dang tu tao moi bang keytool...
        for %%I in ("%JAVA_EXE%") do set "KEYTOOL_EXE=%%~dpIkeytool.exe"
        if not exist "%KEYTOOL_EXE%" set "KEYTOOL_EXE=keytool"
        "%KEYTOOL_EXE%" -genkeypair -v -keystore "debug.keystore" -storepass android -alias androiddebugkey -keypass android -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=Android Debug,O=Android,C=US"
        if errorlevel 1 (
            echo [LOI] Khong tao duoc debug.keystore bang keytool.
            pause
            exit /b 1
        )
        echo [OK] Da tao debug.keystore cuc bo moi.
    )
)

:: 4. Tien hanh build APK Debug
echo.
echo [..] Dang build APK Debug (lan dau co the mat vai phut de tai thu vien)...
echo.

if exist "gradlew.bat" (
    call gradlew.bat :app:assembleDebug
) else if exist "gradle\wrapper\gradle-wrapper.jar" (
    "%JAVA_EXE%" "-Dorg.gradle.appname=gradlew" -classpath "%~dp0gradle\wrapper\gradle-wrapper.jar" org.gradle.wrapper.GradleWrapperMain :app:assembleDebug
) else (
    where gradle >nul 2>nul
    if errorlevel 1 (
        echo [LOI] Khong tim thay gradlew.bat, gradle-wrapper.jar hoac gradle tren may.
        pause
        exit /b 1
    )
    call gradle :app:assembleDebug
)

if errorlevel 1 (
    echo.
    echo [LOI] Build that bai. Vui long xem thong bao loi o tren.
    pause
    exit /b 1
)

set "APK_PATH=%~dp0app\build\outputs\apk\debug\app-debug.apk"
if not exist "%APK_PATH%" (
    echo [LOI] Build xong nhung khong tim thay file APK tai: %APK_PATH%
    pause
    exit /b 1
)

copy /y "%APK_PATH%" "%~dp0ShieldLock-debug.apk" >nul
echo.
echo ========================================================
echo   BUILD THANH CONG!
echo   File APK: %~dp0ShieldLock-debug.apk
echo ========================================================
echo.

:: 5. Tuy chon cai thang qua ADB neu da cam dien thoai
set "ADB_EXE=%ANDROID_SDK_ROOT%\platform-tools\adb.exe"
if exist "%ADB_EXE%" (
    set /p INSTALL_NOW="Ban co muon cai thang APK vao dien thoai dang cam USB khong? (Y/N): "
    if /i "%INSTALL_NOW%"=="Y" (
        echo [..] Dang kiem tra thiet bi ket noi...
        "%ADB_EXE%" devices
        "%ADB_EXE%" install -r "%~dp0ShieldLock-debug.apk"
        if errorlevel 1 (
            echo [CANH BAO] Khong cai duoc qua ADB. Hay kiem tra USB Debugging hoac chep file ShieldLock-debug.apk vao may.
        ) else (
            echo [OK] Da cai ShieldLock len dien thoai!
        )
    )
)

echo.
pause
endlocal
