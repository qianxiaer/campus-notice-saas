# -*- coding: utf-8 -*-
r"""
本地设备配置存储与管理模块
支持单 exe 绿色免配置运行：
- 默认连接已部署生产中台 (43.180.203.248:18080)
- 运行数据与设备标识自动保存在 %APPDATA%\CampusNoticeReceiver\config.json
- 如果同目录下存在 config.json，则优先支持现场自定义覆盖
"""
import sys
import os
import json
import uuid
import logging

logger = logging.getLogger("ConfigStore")

# 1. 优先获取同目录 config.json（便于高级覆盖），若无则存放在 %APPDATA%
LOCAL_DIR_CONFIG = os.path.join(os.path.dirname(os.path.dirname(os.path.abspath(__file__))), "config.json")

APPDATA_DIR = os.path.join(os.environ.get("APPDATA", os.path.expanduser("~")), "CampusNoticeReceiver")
APPDATA_CONFIG = os.path.join(APPDATA_DIR, "config.json")

DEFAULT_CONFIG = {
    "device_uuid": "",
    "device_name": "多媒体教室主屏",
    "school_id": 1,
    "server_ws_url": "ws://43.180.203.248:18080/ws/device",
    "server_http_url": "http://43.180.203.248:18080",
    "room_name": "演示教学主屏",
    "current_class_id": 0,
    "current_class_name": "未绑定班级",
    "is_paired": False,
    "pair_code": "",
    "tts_enabled_default": True,
    "tts_volume": 100,
    "tts_rate": 0,
    "autostart_initialized": False
}

class ConfigStore:
    def __init__(self):
        self.config = dict(DEFAULT_CONFIG)
        self.config_path = self._determine_config_path()
        self.load()

    def _determine_config_path(self):
        # 1. 如果是 PyInstaller 打包后的独立 exe 环境
        if getattr(sys, 'frozen', False):
            exe_dir = os.path.dirname(os.path.abspath(sys.executable))
            exe_config = os.path.join(exe_dir, "config.json")
            # 若现场用户在 exe 同级放了 config.json，允许高级覆盖
            if os.path.exists(exe_config):
                return exe_config
            # 否则纯绿色免配置运行：持久化存储于用户 AppData 目录
            try:
                os.makedirs(APPDATA_DIR, exist_ok=True)
                return APPDATA_CONFIG
            except Exception:
                return exe_config
        else:
            # 2. 源码开发调试模式
            if os.path.exists(LOCAL_DIR_CONFIG):
                return LOCAL_DIR_CONFIG
            try:
                os.makedirs(APPDATA_DIR, exist_ok=True)
                return APPDATA_CONFIG
            except Exception:
                return LOCAL_DIR_CONFIG

    def load(self):
        if os.path.exists(self.config_path):
            try:
                with open(self.config_path, "r", encoding="utf-8") as f:
                    data = json.load(f)
                    self.config.update(data)
                    logger.info("已加载本地配置: %s", self.config_path)
            except Exception as e:
                logger.error("读取本地配置失败，采用默认值: %s", e)

        # 确保默认的公网服务器地址不会被过期的旧 127.0.0.1 锁死（如用户此前调试存留）
        if "127.0.0.1" in self.config.get("server_ws_url", ""):
            self.config["server_ws_url"] = DEFAULT_CONFIG["server_ws_url"]
            self.config["server_http_url"] = DEFAULT_CONFIG["server_http_url"]
            self.save()

        # 若未生成过设备 UUID，则自动生成唯一标识
        if not self.config.get("device_uuid"):
            short_id = uuid.uuid4().hex[:8].upper()
            self.config["device_uuid"] = f"WIN-CLS-{short_id}"
            self.save()
            logger.info("已初始化新设备唯一标识: %s", self.config["device_uuid"])

    def save(self):
        try:
            parent_dir = os.path.dirname(self.config_path)
            if parent_dir and not os.path.exists(parent_dir):
                os.makedirs(parent_dir, exist_ok=True)
            with open(self.config_path, "w", encoding="utf-8") as f:
                json.dump(self.config, f, ensure_ascii=False, indent=2)
            logger.info("配置保存成功: %s", self.config_path)
        except Exception as e:
            logger.error("保存配置失败: %s", e)

    def get(self, key, default=None):
        return self.config.get(key, default)

    def set(self, key, value):
        self.config[key] = value
        self.save()

    def update(self, **kwargs):
        self.config.update(kwargs)
        self.save()

config_store = ConfigStore()
