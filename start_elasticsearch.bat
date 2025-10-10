@echo off
echo 正在启动 Elasticsearch...
echo 请确保 Elasticsearch 已解压到正确位置

REM 请修改下面的路径为你的 Elasticsearch 实际安装路径
REM 例如：C:\elasticsearch-9.15.0\bin\elasticsearch.bat
set ES_HOME=C:\elasticsearch-9.15.0
set ES_BIN=%ES_HOME%\bin\elasticsearch.bat

if not exist "%ES_BIN%" (
    echo 错误：找不到 Elasticsearch 安装路径
    echo 请修改此文件中的 ES_HOME 变量为正确的路径
    pause
    exit /b 1
)

cd /d "%ES_HOME%\bin"
call elasticsearch.bat

pause
