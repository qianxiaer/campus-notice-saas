# -*- coding: utf-8 -*-
"""
智慧校园大屏协同通知系统 - 教室 Windows 接收客户端主程序
特性：
- 零黑框启动，直接弹出大屏主控看板页面
- 首次运行默认开启 Windows 开机自启动
- 最小化隐藏至系统托盘，后台持续长连接守护
- 双弹窗模式：全屏强提醒 (FULLSCREEN) 与 屏幕顶部跑马灯横幅 (BANNER)
- Windows 原生 SAPI 普通话语音朗读
- 毫秒级展示 ACK 回执闭环
"""
import sys
import os
import time
import socket
import logging
import threading
import urllib.request
import json
import tkinter as tk
from PIL import Image, ImageDraw
import pystray

from config_store import config_store
from tts_engine import tts_engine
from ws_client import ClassroomWsClient
from ui_notice_fullscreen import NoticeFullscreenWindow
from ui_notice_banner import NoticeBannerWindow
from ui_pair_guide import PairGuideWindow
import autostart

# 配置日志
logging.basicConfig(
    level=logging.INFO,
    format="%(asctime)s [%(levelname)s] %(name)s: %(message)s"
)
logger = logging.getLogger("ReceiverApp")

class ClassroomReceiverApp:
    def __init__(self):
        self.root = tk.Tk()
        self.root.withdraw() # 隐藏 Tkinter 根主容器，业务由独立 Toplevel/看板承载

        self.current_popup = None
        self.current_notice_id = None
        self.pair_window = None

        self.tray_icon = None
        self.ws_client = None

        # 1. 单实例检测端口互斥，防止多开
        self._ensure_single_instance()

        # 2. 首次运行默认开启开机自启
        self._init_autostart_first_time()

    def _ensure_single_instance(self):
        """利用本地固定端口互斥防止多开"""
        try:
            self._lock_socket = socket.socket(socket.AF_INET, socket.SOCK_STREAM)
            self._lock_socket.bind(('127.0.0.1', 39981))
        except socket.error:
            logger.warning("已检测到另一教室大屏客户端实例正在运行，本进程自动退出。")
            sys.exit(0)

    def _init_autostart_first_time(self):
        """首次运行默认写入注册表开机自启"""
        if not config_store.get("autostart_initialized", False):
            logger.info("首次启动大屏接收端，默认配置 Windows 开机自启...")
            autostart.set_autostart(True)
            config_store.set("autostart_initialized", True)

    def start(self):
        logger.info("启动智慧校园大屏客户端 [DeviceUUID: %s]", config_store.get("device_uuid"))

        # 1. 尝试向服务端主动登记一次，同步教室最新元数据
        threading.Thread(target=self._sync_device_with_backend, daemon=True).start()

        # 2. 启动 WebSocket 长连接
        self.ws_client = ClassroomWsClient(
            on_notice=self._on_notice_received,
            on_recall=self._on_notice_recalled,
            on_status_change=self._on_ws_status_change,
            on_paired=self._on_paired_success,
            on_unpaired=self._on_unpaired_received
        )
        self.ws_client.start()

        # 3. 后台线程启动系统托盘
        threading.Thread(target=self._run_tray, daemon=True).start()

        # 4. 核心需求：程序打开后不只进托盘，直接展示主看板页面！
        self.root.after(100, self._open_pair_window_ui)

        # 5. 进入 Tkinter 消息主循环
        self.root.mainloop()

    def _sync_device_with_backend(self):
        """通过 HTTP 接口向服务端注册或同步设备信息"""
        http_url = config_store.get("server_http_url", "http://43.180.203.248:18080")
        api_url = f"{http_url}/api/device/register"
        payload = {
            "schoolId": config_store.get("school_id", 1),
            "deviceUuid": config_store.get("device_uuid"),
            "deviceModel": "Seewo Windows OPS TouchScreen",
            "ipAddress": "127.0.0.1",
            "roomName": config_store.get("room_name", "多媒体教室主屏")
        }

        try:
            req = urllib.request.Request(
                api_url,
                data=json.dumps(payload).encode("utf-8"),
                headers={"Content-Type": "application/json"}
            )
            with urllib.request.urlopen(req, timeout=5) as resp:
                res_data = json.loads(resp.read().decode("utf-8"))
                if res_data.get("code") == 200 and res_data.get("data"):
                    info = res_data["data"]
                    c_name = info.get("currentClassName") or info.get("className") or "未绑定班级"
                    is_p = info.get("isPaired")
                    if is_p is None:
                        is_p = bool(info.get("currentClassId"))
                    config_store.update(
                        room_name=info.get("roomName", config_store.get("room_name")),
                        current_class_name=c_name,
                        current_class_id=info.get("currentClassId", 0),
                        is_paired=bool(is_p),
                        pair_code=info.get("pairCode", "")
                    )
                    logger.info("开机设备同步成功: %s (服务班级: %s, 已绑定: %s)", info.get("roomName"), c_name, is_p)
                    # 界面若已打开，同步刷新
                    if self.pair_window:
                        self.root.after(0, lambda: self.pair_window.update_status(bool(is_p), info.get("roomName"), c_name))
        except Exception as e:
            logger.info("暂未连通服务端 HTTP 注册接口，后续依赖 WebSocket 自动握手: %s", e)

    def _on_notice_received(self, notice_data: dict):
        """线程安全分发：将展示通知请求转发到 Tkinter UI 主线程"""
        self.root.after(0, lambda: self._show_notice_ui(notice_data))

    def _show_notice_ui(self, notice_data: dict):
        """在 UI 主线程执行弹窗渲染与语音播放"""
        # 若已有弹窗，先关闭旧的
        if self.current_popup:
            try:
                self.current_popup.close()
            except Exception:
                pass
            self.current_popup = None

        self.current_notice_id = notice_data.get("noticeId")
        display_mode = notice_data.get("displayMode", "FULLSCREEN").upper()

        logger.info("正在呈现大屏通知 [NoticeId: %s, 模式: %s]", self.current_notice_id, display_mode)

        # 1. 唤起对应模式的 UI 窗口
        if display_mode == "BANNER":
            self.current_popup = NoticeBannerWindow(
                self.root,
                notice_data,
                on_dismiss=self._on_notice_dismissed
            )
        else: # 默认 FULLSCREEN
            self.current_popup = NoticeFullscreenWindow(
                self.root,
                notice_data,
                on_dismiss=self._on_notice_dismissed
            )

        # 2. 语音播报
        if notice_data.get("ttsEnabled", 1) == 1:
            content = notice_data.get("content", "")
            tts_engine.speak(content)

    def _on_notice_dismissed(self, notice_id):
        """弹窗关闭/倒计时结束时触发，回传 ACK 回执"""
        logger.info("通知展示结束，准备回传 ACK 回执 [NoticeId: %s]", notice_id)
        if self.ws_client and notice_id:
            self.ws_client.send_ack(notice_id, status="DISPLAYED")
        self.current_popup = None
        self.current_notice_id = None

    def _on_notice_recalled(self, notice_id):
        """服务端下发撤回指令"""
        self.root.after(0, lambda: self._handle_recall_ui(notice_id))

    def _handle_recall_ui(self, notice_id):
        if self.current_notice_id == notice_id:
            logger.info("立即关闭被撤回的通知窗口 [NoticeId: %s]", notice_id)
            tts_engine.stop()
            if self.current_popup:
                self.current_popup.close()
                self.current_popup = None
            self.current_notice_id = None

    def _on_paired_success(self, data: dict):
        """收到服务端推送的大屏激活配对成功信令"""
        self.root.after(0, lambda: self._handle_paired_ui(data))

    def _handle_paired_ui(self, data: dict):
        room_name = data.get("roomName", config_store.get("room_name"))
        class_name = data.get("className", "新绑定班级")
        logger.info("🎉 大屏激活绑定成功！[物理教室: %s, 班级: %s]", room_name, class_name)

        # 1. 刷新看板界面状态
        if self.pair_window:
            try:
                self.pair_window.update_status(True, room_name, class_name)
            except Exception as e:
                logger.error("更新主看板界面异常: %s", e)

        # 2. 语音播报大屏激活成功
        tts_engine.speak(f"大屏设备激活成功，已绑定至{class_name}")

        # 3. 更新系统托盘提示
        if self.tray_icon:
            self.tray_icon.title = f"校园大屏守护 [🟢 已绑定] - {room_name} ({class_name})"

    def _on_unpaired_received(self, data: dict):
        """收到服务端推送的大屏解绑/置为闲置信令"""
        self.root.after(0, lambda: self._handle_unpaired_ui(data))

    def _handle_unpaired_ui(self, data: dict):
        new_pair_code = data.get("pairCode", "")
        logger.info("⚠️ 设备已从学校解绑置为闲置，恢复待激活状态，新配对码: %s", new_pair_code)

        # 1. 刷新主看板界面并重新拉起窗口
        if self.pair_window and hasattr(self.pair_window, 'win') and self.pair_window.win:
            try:
                self.pair_window.update_status(False, "未命名物理教室", "未绑定班级")
                self.pair_window.update_code(new_pair_code)
                self.pair_window.show_window()
            except Exception as e:
                logger.error("更新解绑主看板界面异常: %s", e)

        # 2. 语音播报大屏解绑
        tts_engine.speak("大屏设备已从学校解绑，恢复为待激活状态")

        # 3. 更新系统托盘提示
        if self.tray_icon:
            self.tray_icon.title = f"校园大屏守护 [⏳ 待绑定] - 配对码 {new_pair_code}"

    def _on_ws_status_change(self, is_connected: bool, info_dict):
        """长连接状态变更更新托盘提示及看板界面"""
        room = config_store.get("room_name", "多媒体教室")
        cls = config_store.get("current_class_name", "")
        is_paired = config_store.get("is_paired", False)

        if self.tray_icon:
            status_text = "🟢 已连接" if is_connected else "🔴 断开中"
            title_text = f"校园大屏守护 [{status_text}] - {room}"
            if is_paired and cls and cls != "未绑定班级":
                title_text += f" ({cls})"
            self.tray_icon.title = title_text

        # 同步更新看板界面的在线状态
        if self.pair_window:
            try:
                self.root.after(0, lambda: self.pair_window.update_server_status(is_connected))
                if info_dict:
                    p_state = info_dict.get("isPaired", is_paired)
                    r_name = info_dict.get("roomName", room)
                    c_name = info_dict.get("className", cls)
                    self.root.after(0, lambda: self.pair_window.update_status(p_state, r_name, c_name))
            except Exception:
                pass

    def _create_tray_image(self):
        """动态生成绿色校园铃铛托盘图标"""
        width, height = 64, 64
        image = Image.new("RGBA", (width, height), (0, 0, 0, 0))
        draw = ImageDraw.Draw(image)

        # 绘制深绿科技感圆形底板
        draw.ellipse([4, 4, 60, 60], fill="#059669", outline="#10B981", width=2)
        # 绘制金黄色铃铛钟体
        draw.polygon([(32, 14), (46, 40), (18, 40)], fill="#FCD34D")
        draw.rectangle([16, 40, 48, 44], fill="#F59E0B")
        draw.ellipse([28, 44, 36, 50], fill="#FCD34D")
        return image

    def _run_tray(self):
        """托盘图标与操作菜单"""
        icon_img = self._create_tray_image()

        menu = pystray.Menu(
            pystray.MenuItem("🏫 智慧校园大屏协同客户端", None, enabled=False),
            pystray.Menu.SEPARATOR,
            pystray.MenuItem("🖥️ 打开主控看板页面", self._show_pair_window, default=True),
            pystray.MenuItem("🔔 测试全屏强提醒", self._test_fullscreen_popup),
            pystray.MenuItem("📌 测试顶部跑马横幅", self._test_banner_popup),
            pystray.Menu.SEPARATOR,
            pystray.MenuItem("🔄 重新连接中台", self._reconnect_ws),
            pystray.MenuItem("🚪 退出大屏客户端", self._exit_app)
        )

        self.tray_icon = pystray.Icon("CampusNoticeClient", icon_img, "校园大屏客户端守护", menu)
        self.tray_icon.run()

    def _test_fullscreen_popup(self, icon=None, item=None):
        test_data = {
            "noticeId": 99991,
            "senderName": "教务处",
            "noticeType": "应急演练",
            "displayMode": "FULLSCREEN",
            "content": "【全屏强提醒测试】全体师生请注意，大屏协同客户端接收正常，本条为演练提示！",
            "ttsEnabled": 1,
            "durationSec": 10
        }
        self.root.after(0, lambda: self._show_notice_ui(test_data))

    def _test_banner_popup(self, icon=None, item=None):
        test_data = {
            "noticeId": 99992,
            "senderName": "班主任",
            "noticeType": "日常备忘",
            "displayMode": "BANNER",
            "content": "【顶部横幅免打扰】同学们下午好，请值日生放学后及时关窗并检查教室电源。",
            "ttsEnabled": 1,
            "durationSec": 10
        }
        self.root.after(0, lambda: self._show_notice_ui(test_data))

    def _show_pair_window(self, icon=None, item=None):
        self.root.after(0, self._open_pair_window_ui)

    def _open_pair_window_ui(self):
        if self.pair_window and hasattr(self.pair_window, 'win') and self.pair_window.win:
            try:
                self.pair_window.show_window()
                return
            except Exception:
                pass
        self.pair_window = PairGuideWindow(
            self.root,
            on_refresh_code=self._refresh_pair_code,
            on_test_notice=lambda: self._test_fullscreen_popup()
        )

    def _refresh_pair_code(self):
        http_url = config_store.get("server_http_url", "http://43.180.203.248:18080")
        device_uuid = config_store.get("device_uuid")
        api_url = f"{http_url}/api/device/pair-code/refresh?deviceUuid={device_uuid}"
        try:
            req = urllib.request.Request(api_url, data=b"", headers={}, method="POST")
            with urllib.request.urlopen(req, timeout=5) as resp:
                data = json.loads(resp.read().decode("utf-8"))
                if data.get("code") == 200 and data.get("data"):
                    new_code = data["data"].get("pairCode")
                    config_store.set("pair_code", new_code)
                    return new_code
        except Exception as e:
            logger.error("刷新配对码失败: %s", e)
        return None

    def _reconnect_ws(self, icon=None, item=None):
        if self.ws_client:
            self.ws_client.stop()
            time.sleep(1)
            self.ws_client.start()

    def _exit_app(self, icon=None, item=None):
        logger.info("退出客户端守护进程...")
        if self.tray_icon:
            self.tray_icon.stop()
        if self.ws_client:
            self.ws_client.stop()
        self.root.after(0, self.root.destroy)
        os._exit(0)

if __name__ == "__main__":
    app = ClassroomReceiverApp()
    app.start()
