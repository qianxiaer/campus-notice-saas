@echo off
chcp 65001 >nul
echo ========================================================
echo   智慧校园大屏协同通知系统 - 教师移动发信端 (5174)
echo ========================================================
echo.
echo 正在启动教师移动发信台...
echo 移动端体验地址: http://localhost:5174
echo.
cd /d "%~dp0teacher-uniapp"
npm run dev
pause
