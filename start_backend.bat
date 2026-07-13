@echo off
chcp 65001 >nul
echo ==========================================
echo 灵山圣境智慧景区 - 后端启动脚本
echo ==========================================
echo.

REM 检查Java环境
java -version >nul 2>&1
if %errorlevel% neq 0 (
    echo [错误] 未找到Java环境，请安装JDK 17+
    pause
    exit /b 1
)

echo [信息] Java环境检测通过

REM 检查Maven环境
mvn -v >nul 2>&1
if %errorlevel% neq 0 (
    echo [错误] 未找到Maven环境，请安装Maven 3.8+
    pause
    exit /b 1
)

echo [信息] Maven环境检测通过
echo [信息] 正在编译并启动Spring Boot服务（端口: 8088）...
echo.

cd /d "%~dp0server"
mvn spring-boot:run

pause
