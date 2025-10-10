@echo off
echo ========================================
echo    Elasticsearch 服务验证工具
echo ========================================
echo.

echo 1. 检查服务状态...
sc query Elasticsearch 2>nul | find "%errorlevel%" >nul
if %errorlevel% neq 0 (
    echo ❌ Elasticsearch 服务不存在
) else (
    echo ✅ Elasticsearch 服务存在
    sc query Elasticsearch | findstr "STATE"
)

echo.
echo 2. 检查端口 9200...
netstat -ano | findstr :9200
if %errorlevel% equ 0 (
    echo ✅ Elasticsearch 端口 9200 正在监听
) else (
    echo ❌ Elasticsearch 端口 9200 未监听
)

echo.
echo 3. 测试 Elasticsearch API...
curl -s http://localhost:9200 >nul 2>&1
if %errorlevel% equ 0 (
    echo ✅ Elasticsearch API 响应正常
    echo.
    echo Elasticsearch 状态：
    curl -s http://localhost:9200 2>nul
) else (
    echo ❌ Elasticsearch API 无法访问
)

echo.
echo 按任意键退出...
pause >nul
