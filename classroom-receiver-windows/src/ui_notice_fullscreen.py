# -*- coding: utf-8 -*-
"""
模式一：全屏沉浸置顶强提醒弹窗
适用于：突发紧急广播、放学集体通知、重大校园安全提示等需全班学生高度聚焦的场景。
"""
import tkinter as tk
from tkinter import font as tkfont
import logging

logger = logging.getLogger("NoticeFullscreen")

class NoticeFullscreenWindow:
    def __init__(self, master, notice_data: dict, on_dismiss=None):
        """
        :param master: Tkinter root 窗口
        :param notice_data: 包含 noticeId, content, senderName, noticeType, durationSec 等字段
        :param on_dismiss: 窗口关闭后触发的回调函数 callback(notice_id)
        """
        self.master = master
        self.notice_data = notice_data
        self.notice_id = notice_data.get("noticeId")
        self.on_dismiss = on_dismiss
        self.duration_sec = int(notice_data.get("durationSec", 15))
        self.remaining_sec = self.duration_sec
        self._timer_id = None
        self._is_closed = False

        self.win = tk.Toplevel(master)
        self.setup_window()
        self.build_ui()
        self.start_countdown()

    def setup_window(self):
        self.win.title("校园协同大屏通知 - 全屏强提醒")
        self.win.overrideredirect(True)      # 隐藏系统标题栏与边框
        self.win.attributes("-topmost", True) # 强制最高层置顶，防止被 PPT 遮挡
        self.win.configure(bg="#0B1325")     # 深邃校园科技蓝底色

        # 获取屏幕分辨率并铺满
        screen_w = self.win.winfo_screenwidth()
        screen_h = self.win.winfo_screenheight()
        self.win.geometry(f"{screen_w}x{screen_h}+0+0")

        # 绑定快捷按键与触控点击事件
        self.win.bind("<Escape>", lambda e: self.close())
        self.win.bind("<Button-1>", lambda e: self._on_bg_click(e))

    def build_ui(self):
        screen_w = self.win.winfo_screenwidth()
        screen_h = self.win.winfo_screenheight()

        # 中央卡片容器
        card_w = min(int(screen_w * 0.78), 1200)
        card_h = min(int(screen_h * 0.72), 700)

        self.card = tk.Frame(
            self.win,
            bg="#162238",
            highlightthickness=2,
            highlightbackground="#3B82F6",
            padx=40,
            pady=30
        )
        self.card.place(relx=0.5, rely=0.5, anchor="center", width=card_w, height=card_h)
        self.card.bind("<Button-1>", lambda e: "break") # 点击卡片内部不触发背景速关

        # 1. 顶部 Header：分类徽标 + 发信人
        header_frame = tk.Frame(self.card, bg="#162238")
        header_frame.pack(fill="x", pady=(0, 20))

        notice_type = self.notice_data.get("noticeType", "校园通知")
        is_urgent = "加急" in notice_type or "紧急" in notice_type
        tag_bg = "#EF4444" if is_urgent else "#2563EB"
        tag_text = f"🚨 {notice_type}" if is_urgent else f"📢 {notice_type}"

        type_tag = tk.Label(
            header_frame,
            text=f" {tag_text} ",
            font=("Microsoft YaHei", 14, "bold"),
            fg="#FFFFFF",
            bg=tag_bg,
            padx=12,
            pady=4
        )
        type_tag.pack(side="left")

        sender_name = self.notice_data.get("senderName", "教师")
        sender_lbl = tk.Label(
            header_frame,
            text=f"发信人：{sender_name} 老师",
            font=("Microsoft YaHei", 14),
            fg="#94A3B8",
            bg="#162238",
            padx=16
        )
        sender_lbl.pack(side="left")

        # 右上角快捷关闭十字
        close_x = tk.Label(
            header_frame,
            text="✕",
            font=("Arial", 18, "bold"),
            fg="#64748B",
            bg="#162238",
            cursor="hand2"
        )
        close_x.pack(side="right")
        close_x.bind("<Button-1>", lambda e: self.close())

        # 2. 中间通知正文（大字号自适应多行居中显示）
        content_frame = tk.Frame(self.card, bg="#162238")
        content_frame.pack(fill="both", expand=True, pady=10)

        content_text = self.notice_data.get("content", "")
        # 根据文本长度动态调节字号 (24 ~ 36 pt)
        font_size = 34 if len(content_text) <= 50 else (28 if len(content_text) <= 100 else 24)

        self.content_lbl = tk.Label(
            content_frame,
            text=content_text,
            font=("Microsoft YaHei", font_size, "bold"),
            fg="#F8FAFC",
            bg="#162238",
            wraplength=card_w - 100,
            justify="center"
        )
        self.content_lbl.pack(expand=True)

        # 3. 底部操作区：大尺寸触控已阅按钮 + 倒计时提示
        footer_frame = tk.Frame(self.card, bg="#162238")
        footer_frame.pack(fill="x", pady=(20, 0))

        self.btn_ack = tk.Button(
            footer_frame,
            text=f"我知道了 · 已阅 ({self.remaining_sec}s)",
            font=("Microsoft YaHei", 16, "bold"),
            fg="#FFFFFF",
            bg="#10B981",
            activebackground="#059669",
            activeforeground="#FFFFFF",
            relief="flat",
            padx=32,
            pady=10,
            cursor="hand2",
            command=self.close
        )
        self.btn_ack.pack(side="bottom")

        hint_lbl = tk.Label(
            footer_frame,
            text="点击空白处或按 Esc 键可快速关闭，不影响当前教学",
            font=("Microsoft YaHei", 10),
            fg="#64748B",
            bg="#162238",
            pady=6
        )
        hint_lbl.pack(side="bottom")

    def _on_bg_click(self, event):
        # 点击深色半透明背景空白区立即退出
        self.close()

    def start_countdown(self):
        if self._is_closed:
            return
        if self.remaining_sec <= 0:
            self.close()
            return

        self.btn_ack.config(text=f"我知道了 · 已阅 ({self.remaining_sec}s)")
        self.remaining_sec -= 1
        self._timer_id = self.win.after(1000, self.start_countdown)

    def close(self):
        if self._is_closed:
            return
        self._is_closed = True

        if self._timer_id:
            try:
                self.win.after_cancel(self._timer_id)
            except Exception:
                pass

        try:
            self.win.destroy()
        except Exception:
            pass

        logger.info("全屏通知窗口已关闭 [NoticeId: %s]", self.notice_id)
        if self.on_dismiss:
            self.on_dismiss(self.notice_id)
