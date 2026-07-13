@echo off
chcp 65001 >nul
echo ==========================================
echo 灵山圣境智慧景区 - 前端启动脚本
echo ==========================================
echo.

REM 检查Node.js环境
node -v >nul 2>&1
if %errorlevel% neq 0 (
    echo [错误] 未找到Node.js环境，请安装Node.js 18+
    pause
    exit /b 1
)

echo [信息] Node.js环境检测通过
echo [信息] 正在检查依赖...
echo.

cd /d "%~dp0client"

REM 检查node_modules是否存在
if not exist "node_modules" (
    echo [信息] 首次运行，正在安装依赖...
    call npm install
)

echo [信息] 正在启动前端开发服务器...
echo [信息] 访问地址: http://localhost:5173
echo.

call npm run dev

pause
