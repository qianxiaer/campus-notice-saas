@echo off
chcp 65001 >nul
echo ========================================================
echo   智慧校园大屏协同通知系统 - 教室 Windows 接收客户端
echo ========================================================
echo.
echo 正在启动教室大屏守护程序 (含全屏强提醒/顶部横幅双模式)...
cd /d "%~dp0classroom-receiver-windows\src"
py app.py
pause
