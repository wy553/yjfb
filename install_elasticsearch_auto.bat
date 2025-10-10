@echo off
echo 正在自动安装 Elasticsearch 为 Windows 服务...
echo.

REM 设置路径
set ES_HOME=C:\Users\Chronology\Downloads\elasticsearch-8.5.2-windows-x86_64
set NSSM_HOME=C:\nssm\nssm-2.24\win64

REM 检查 Elasticsearch 是否存在
if not exist "%ES_HOME%\bin\elasticsearch.bat" (
    echo 错误：找不到 Elasticsearch 安装路径
    echo 请确认路径：%ES_HOME%
    pause
    exit /b 1
)

REM 检查 NSSM 是否存在
if not exist "%NSSM_HOME%\nssm.exe" (
    echo 错误：找不到 NSSM 工具
    echo 请确认路径：%NSSM_HOME%
    pause
    exit /b 1
)

echo Elasticsearch 路径：%ES_HOME%
echo NSSM 路径：%NSSM_HOME%
echo.

REM 自动安装服务（命令行方式）
echo 正在安装 Elasticsearch 服务...
"%NSSM_HOME%\nssm.exe" install Elasticsearch "%ES_HOME%\bin\elasticsearch.bat"
"%NSSM_HOME%\nssm.exe" set Elasticsearch AppDirectory "%ES_HOME%\bin"
"%NSSM_HOME%\nssm.exe" set Elasticsearch DisplayName "Elasticsearch 8.5.2"
"%NSSM_HOME%\nssm.exe" set Elasticsearch Description "Elasticsearch Search Engine Service"
"%NSSM_HOME%\nssm.exe" set Elasticsearch Start SERVICE_AUTO_START

echo 服务安装完成！
echo.

REM 启动服务
echo 正在启动 Elasticsearch 服务...
net start Elasticsearch

if %ERRORLEVEL% EQU 0 (
    echo.
    echo ✅ Elasticsearch 服务启动成功！
    echo 现在 Elasticsearch 会在开机时自动启动
    echo.
    echo 管理命令：
    echo   启动：net start Elasticsearch
    echo   停止：net stop Elasticsearch
    echo   删除：sc delete Elasticsearch
) else (
    echo.
    echo ❌ Elasticsearch 服务启动失败
    echo 请检查错误信息并手动启动服务
)

echo.
pause
