# -*- coding: utf-8 -*-
"""
教室大屏 WebSocket 长连接守护线程模块
负责与服务端全双工通讯、心跳保活、断线重连及指令分发。
"""
import time
import json
import threading
import logging
import websocket
from config_store import config_store

logger = logging.getLogger("WsClient")

class ClassroomWsClient:
    def __init__(self, on_notice=None, on_recall=None, on_status_change=None, on_paired=None, on_unpaired=None):
        self.on_notice = on_notice
        self.on_recall = on_recall
        self.on_status_change = on_status_change
        self.on_paired = on_paired
        self.on_unpaired = on_unpaired

        self.ws = None
        self._is_running = False
        self._connected = False
        self._thread = None
        self._ping_thread = None
        self._lock = threading.Lock()

    def start(self):
        if self._is_running:
            return
        self._is_running = True
        self._thread = threading.Thread(target=self._run_loop, daemon=True, name="WS-Daemon-Thread")
        self._thread.start()

    def stop(self):
        self._is_running = False
        if self.ws:
            try:
                self.ws.close()
            except Exception:
                pass

    def is_connected(self):
        return self._connected

    def _run_loop(self):
        while self._is_running:
            ws_url = config_store.get("server_ws_url", "ws://43.180.203.248:18080/ws/device")
            logger.info("尝试建立与大屏中台的 WebSocket 连接: %s", ws_url)

            try:
                self.ws = websocket.WebSocketApp(
                    ws_url,
                    on_open=self._on_open,
                    on_message=self._on_message,
                    on_error=self._on_error,
                    on_close=self._on_close
                )
                self.ws.run_forever(ping_interval=0)
            except Exception as e:
                logger.error("WebSocket 连接异常: %s", e)

            self._set_connected(False)
            if self._is_running:
                logger.info("连接已断开，将在 3 秒后尝试自动重连...")
                time.sleep(3)

    def _on_open(self, ws):
        logger.info("WebSocket 连接建立成功！正在发起终端 AUTH 身份认证...")
        self._set_connected(True)

        # 立即发送 AUTH 鉴权报文
        device_uuid = config_store.get("device_uuid")
        auth_msg = {
            "action": "AUTH",
            "deviceUuid": device_uuid
        }
        self.send_json(auth_msg)

        # 启动心跳守护线程
        if self._ping_thread is None or not self._ping_thread.is_alive():
            self._ping_thread = threading.Thread(target=self._heartbeat_loop, daemon=True, name="WS-Ping-Thread")
            self._ping_thread.start()

    def _on_message(self, ws, message):
        logger.debug("收到服务端报文: %s", message)
        try:
            data = json.loads(message)
            action = data.get("action", "").upper()

            if action == "AUTH_SUCCESS":
                logger.info("终端身份认证通过: %s", data)
                config_store.update(
                    room_name=data.get("roomName", config_store.get("room_name")),
                    current_class_name=data.get("className", config_store.get("current_class_name")),
                    is_paired=data.get("isPaired", False),
                    pair_code=data.get("pairCode", config_store.get("pair_code"))
                )
                if self.on_status_change:
                    self.on_status_change(True, data)

            elif action == "PAIRED_SUCCESS":
                logger.info("🎉 收到服务端下发的配对绑定成功指令: %s", data)
                room_name = data.get("roomName", config_store.get("room_name"))
                class_name = data.get("className", "")
                class_id = data.get("classId", 0)
                config_store.update(
                    room_name=room_name,
                    current_class_name=class_name,
                    current_class_id=class_id,
                    is_paired=True,
                    pair_code=""
                )
                if self.on_paired:
                    self.on_paired(data)

            elif action == "UNPAIRED_NOTICE":
                logger.info("⚠️ 收到服务端下发的设备解绑置为闲置指令: %s", data)
                new_pair_code = data.get("pairCode", "")
                config_store.update(
                    room_name="未命名物理教室",
                    current_class_name="未绑定班级",
                    current_class_id=0,
                    is_paired=False,
                    pair_code=new_pair_code
                )
                if self.on_unpaired:
                    self.on_unpaired(data)

            elif action == "PONG":
                logger.debug("收到心跳响应 PONG")

            elif action == "SHOW_NOTICE":
                logger.info("🔔 收到新通知下发指令 [NoticeId: %s, 模式: %s]", data.get("noticeId"), data.get("displayMode"))
                if self.on_notice:
                    self.on_notice(data)

            elif action == "RECALL_NOTICE":
                notice_id = data.get("noticeId")
                logger.info("🛑 收到通知撤回指令 [NoticeId: %s]", notice_id)
                if self.on_recall:
                    self.on_recall(notice_id)

            else:
                logger.info("收到未知指令 action: %s", action)

        except Exception as e:
            logger.error("解析服务端消息失败: %s, 原始数据: %s", e, message)

    def _on_error(self, ws, error):
        logger.warning("WebSocket 发生错误: %s", error)

    def _on_close(self, ws, close_status_code, close_msg):
        logger.info("WebSocket 会话关闭: code=%s, msg=%s", close_status_code, close_msg)
        self._set_connected(False)

    def _set_connected(self, status: bool):
        self._connected = status
        if self.on_status_change:
            self.on_status_change(status, None)

    def _heartbeat_loop(self):
        while self._is_running:
            time.sleep(25)
            if self._connected and self.ws:
                try:
                    ping_msg = {
                        "action": "PING",
                        "deviceUuid": config_store.get("device_uuid")
                    }
                    self.send_json(ping_msg)
                except Exception as e:
                    logger.warning("发送心跳失败: %s", e)

    def send_json(self, data: dict):
        if self.ws and self._connected:
            try:
                msg = json.dumps(data, ensure_ascii=False)
                self.ws.send(msg)
                return True
            except Exception as e:
                logger.error("发送 WebSocket 消息失败: %s", e)
        return False

    def send_ack(self, notice_id: int, status: str = "DISPLAYED", error_msg: str = None):
        """
        向云端回传大屏展示已闭环 ACK 回执
        """
        ack_payload = {
            "action": "ACK",
            "deviceUuid": config_store.get("device_uuid"),
            "noticeId": notice_id,
            "status": status,
            "errorMsg": error_msg
        }
        logger.info("📤 正在回传大屏展示 ACK 回执: %s", ack_payload)
        return self.send_json(ack_payload)
