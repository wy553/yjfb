@echo off
echo ========================================
echo    Elasticsearch Windows 服务安装器
echo ========================================
echo.

REM 检查管理员权限
net session >nul 2>&1
if %errorLevel% neq 0 (
    echo 错误：需要管理员权限才能安装服务
    echo 请右键点击此文件，选择"以管理员身份运行"
    pause
    exit /b 1
)

REM 设置路径
set ES_HOME=C:\Users\Chronology\Downloads\elasticsearch-8.5.2-windows-x86_64
set NSSM_HOME=C:\nssm\nssm-2.24\win64

echo 检查 Elasticsearch 安装路径...
if not exist "%ES_HOME%\bin\elasticsearch.bat" (
    echo 错误：找不到 Elasticsearch 安装路径
    echo 请确认路径：%ES_HOME%
    echo.
    echo 如果路径不正确，请修改此文件中的 ES_HOME 变量
    pause
    exit /b 1
)

echo 检查 NSSM 工具...
if not exist "%NSSM_HOME%\nssm.exe" (
    echo 错误：找不到 NSSM 工具
    echo 请确认路径：%NSSM_HOME%
    pause
    exit /b 1
)

echo ✅ 路径检查通过
echo.

echo 正在安装 Elasticsearch 服务...
echo 服务名称：Elasticsearch
echo 安装路径：%ES_HOME%\bin\elasticsearch.bat
echo.

REM 安装服务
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

echo ✅ 服务配置完成
echo.

echo 正在启动 Elasticsearch 服务...
net start Elasticsearch

if %ERRORLEVEL% EQU 0 (
    echo.
    echo ========================================
    echo ✅ 安装成功！
    echo ========================================
    echo.
    echo Elasticsearch 服务已安装并启动
    echo 现在会在开机时自动启动
    echo.
    echo 管理命令：
    echo   启动服务：net start Elasticsearch
    echo   停止服务：net stop Elasticsearch
    echo   删除服务：sc delete Elasticsearch
    echo.
    echo 验证服务：
    echo   检查端口：netstat -ano ^| findstr :9200
    echo   测试连接：curl http://localhost:9200
    echo.
) else (
    echo.
    echo ========================================
    echo ❌ 服务启动失败
    echo ========================================
    echo.
    echo 请检查错误信息并手动启动服务：
    echo   net start Elasticsearch
    echo.
)

echo 按任意键退出...
pause >nul