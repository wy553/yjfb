@echo off
echo 正在启动 Elasticsearch 服务...
echo.

REM 检查管理员权限
net session >nul 2>&1
if %errorLevel% neq 0 (
    echo 错误：需要管理员权限才能启动服务
    echo 请右键点击此文件，选择"以管理员身份运行"
    pause
    exit /b 1
)

echo 检查 Elasticsearch 服务状态...
sc query Elasticsearch >nul 2>&1
if %errorLevel% neq 0 (
    echo 错误：Elasticsearch 服务未安装
    echo 请先运行 install_elasticsearch_service.bat 安装服务
    pause
    exit /b 1
)

echo 正在启动 Elasticsearch 服务...
net start Elasticsearch

if %ERRORLEVEL% EQU 0 (
    echo.
    echo ✅ Elasticsearch 服务启动成功！
    echo.
    echo 验证服务：
    echo   检查端口：netstat -ano ^| findstr :9200
    echo   测试连接：curl http://localhost:9200
    echo.
    echo 管理命令：
    echo   停止服务：net stop Elasticsearch
    echo   重启服务：net stop Elasticsearch && net start Elasticsearch
    echo.
) else (
    echo.
    echo ❌ Elasticsearch 服务启动失败
    echo 请检查错误信息
    echo.
)

echo 按任意键退出...
pause >nul
