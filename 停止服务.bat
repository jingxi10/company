@echo off
chcp 65001 >nul
title 报单排单系统 - 停止服务

echo.
echo ========================================
echo   报单排单计划表系统 - 停止服务
echo ========================================
echo.

echo [1/3] 查找并停止前端服务（Node.js）...
for /f "tokens=5" %%a in ('netstat -aon ^| findstr :5173') do (
    taskkill /F /PID %%a >nul 2>&1
    if %errorlevel% equ 0 (
        echo [成功] 前端服务已停止 ^(PID: %%a^)
    )
)

echo [2/3] 查找并停止后端服务（Spring Boot）...
for /f "tokens=5" %%a in ('netstat -aon ^| findstr :8080') do (
    taskkill /F /PID %%a >nul 2>&1
    if %errorlevel% equ 0 (
        echo [成功] 后端服务已停止 ^(PID: %%a^)
    )
)

echo [3/3] 清理完成
echo.
echo ========================================
echo 所有服务已停止
echo ========================================
echo.

pause

