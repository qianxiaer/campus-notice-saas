# -*- coding: utf-8 -*-
r"""
Windows 开机自启动注册表管理模块
注册表路径: HKEY_CURRENT_USER\Software\Microsoft\Windows\CurrentVersion\Run
无需管理员权限，兼容普通教师账户与大屏专用一体机
"""
import sys
import os
import winreg
import logging

logger = logging.getLogger("Autostart")

REG_RUN_KEY = r"Software\Microsoft\Windows\CurrentVersion\Run"
APP_REG_NAME = "CampusNoticeReceiver"

def get_executable_path() -> str:
    """获取当前正在运行的程序绝对路径"""
    if getattr(sys, 'frozen', False):
        # PyInstaller 打包后的单文件 exe 绝对路径
        return os.path.abspath(sys.executable)
    else:
        # 开发调试时指向 python.exe 及入口脚本
        return f'"{sys.executable}" "{os.path.abspath(sys.argv[0])}"'

def is_autostart_enabled() -> bool:
    """检查当前是否已经配置了开机自启动"""
    try:
        with winreg.OpenKey(winreg.HKEY_CURRENT_USER, REG_RUN_KEY, 0, winreg.KEY_READ) as key:
            val, _ = winreg.QueryValueEx(key, APP_REG_NAME)
            return bool(val)
    except FileNotFoundError:
        return False
    except Exception as e:
        logger.warning("读取开机自启注册表失败: %s", e)
        return False

def set_autostart(enable: bool) -> bool:
    """设置或取消开机自启动"""
    try:
        with winreg.OpenKey(winreg.HKEY_CURRENT_USER, REG_RUN_KEY, 0, winreg.KEY_SET_VALUE) as key:
            if enable:
                exe_path = get_executable_path()
                # 包含空格的路径加双引号
                if not exe_path.startswith('"') and ' ' in exe_path:
                    cmd = f'"{exe_path}"'
                else:
                    cmd = exe_path
                winreg.SetValueEx(key, APP_REG_NAME, 0, winreg.REG_SZ, cmd)
                logger.info("已成功启用开机自启: %s -> %s", APP_REG_NAME, cmd)
            else:
                try:
                    winreg.DeleteValue(key, APP_REG_NAME)
                    logger.info("已成功取消开机自启: %s", APP_REG_NAME)
                except FileNotFoundError:
                    pass
        return True
    except Exception as e:
        logger.error("修改开机自启注册表失败: %s", e)
        return False
