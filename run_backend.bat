@echo off
chcp 65001 >nul
echo ========================================================
echo  智慧校园大屏协同通知系统 - 启动后端核心服务 (8080)
echo ========================================================
java -jar server/target/campus-notice-server-1.0.0.jar
pause
