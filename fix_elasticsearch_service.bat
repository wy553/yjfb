@echo off
echo ========================================
echo    Elasticsearch 服务修复工具
echo ========================================
echo.

REM 检查管理员权限
net session >nul 2>&1
if %errorLevel% neq 0 (
    echo 错误：需要管理员权限
    echo 请右键点击此文件，选择"以管理员身份运行"
    pause
    exit /b 1
)

echo 正在删除旧的 Elasticsearch 服务...
sc delete Elasticsearch >nul 2>&1
if %errorLevel% EQU 0 (
    echo ✅ 旧服务删除成功
) else (
    echo ⚠️ 服务可能不存在，继续...
)

echo.
echo 正在重新安装 Elasticsearch 服务...

REM 设置路径
set ES_HOME=C:\Users\Chronology\Downloads\elasticsearch-8.5.2-windows-x86_64
set NSSM_HOME=C:\nssm\nssm-2.24\win64

REM 检查路径
if not exist "%ES_HOME%\bin\elasticsearch.bat" (
    echo ❌ 找不到 Elasticsearch: %ES_HOME%\bin\elasticsearch.bat
    pause
    exit /b 1
)

if not exist "%NSSM_HOME%\nssm.exe" (
    echo ❌ 找不到 NSSM: %NSSM_HOME%\nssm.exe
    pause
    exit /b 1
)

echo ✅ 路径检查通过
echo.

REM 重新安装服务
echo 正在安装服务...
"%NSSM_HOME%\nssm.exe" install Elasticsearch "%ES_HOME%\bin\elasticsearch.bat"
if %ERRORLEVEL% neq 0 (
    echo ❌ 服务安装失败
    pause
    exit /b 1
)

echo ✅ 服务安装成功
echo.

echo 正在配置服务参数...
"%NSSM_HOME%\nssm.exe" set Elasticsearch AppDirectory "%ES_HOME%\bin"
"%NSSM_HOME%\nssm.exe" set Elasticsearch DisplayName "Elasticsearch 8.5.2"
"%NSSM_HOME%\nssm.exe" set Elasticsearch Description "Elasticsearch Search Engine Service"
"%NSSM_HOME%\nssm.exe" set Elasticsearch Start SERVICE_AUTO_START

REM 设置 JVM 堆内存（Java 17 兼容性）
"%NSSM_HOME%\nssm.exe" set Elasticsearch AppParameters ""
"%NSSM_HOME%\nssm.exe" set Elasticsearch AppStdout "%ES_HOME%\logs\service.out"
"%NSSM_HOME%\nssm.exe" set Elasticsearch AppStderr "%ES_HOME%\logs\service.err"

echo ✅ 服务配置完成
echo.

echo 正在启动 Elasticsearch 服务...
net start Elasticsearch

if %ERRORLEVEL% EQU 0 (
    echo.
    echo ========================================
    echo ✅ 修复成功！
    echo ========================================
    echo.
    echo Elasticsearch 服务已启动
    echo 现在可以正常使用了
    echo.
    echo 验证命令：
    echo   netstat -ano ^| findstr :9200
    echo   curl http://localhost:9200
    echo.
) else (
    echo.
    echo ========================================
    echo ❌ 服务启动仍然失败
    echo ========================================
    echo.
    echo 这可能是 Java 版本兼容性问题
    echo Elasticsearch 8.5.2 可能需要 Java 11
    echo 你当前使用的是 Java 17
    echo.
    echo 建议：
    echo 1. 安装 Java 11
    echo 2. 或使用 Docker 版本
    echo.
)

echo 按任意键退出...
pause >nul
