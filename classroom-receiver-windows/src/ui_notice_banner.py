# -*- coding: utf-8 -*-
"""
模式二：屏幕顶部静止横幅 (BANNER 免打扰模式)
适用于：课中免打扰提醒、课前准备、作业收缴提示等场景。
静态居顶悬浮、完整不滚动呈现文字，防止滚动来不及读完，绝不遮挡 PPT 核心课件板书。
"""
import tkinter as tk
import logging

logger = logging.getLogger("NoticeBanner")

class NoticeBannerWindow:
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
        self.win.title("校园大屏通知 - 顶部静止横幅")
        self.win.overrideredirect(True)       # 去掉窗口边框与标题栏
        self.win.attributes("-topmost", True)  # 保持置顶浮于所有应用顶层
        self.win.configure(bg="#0B1325")

        screen_w = self.win.winfo_screenwidth()
        banner_w = min(int(screen_w * 0.90), 1680)
        # 适度增加高度至 64px，使文字完整静态呈现、不滚动、易于阅读
        banner_h = 64
        pos_x = (screen_w - banner_w) // 2
        pos_y = 12  # 紧贴屏幕上端

        self.banner_w = banner_w
        self.banner_h = banner_h
        self.win.geometry(f"{banner_w}x{banner_h}+{pos_x}+{pos_y}")

        # 支持按 ESC 键或点击横幅关闭
        self.win.bind("<Escape>", lambda e: self.close())

    def build_ui(self):
        # 胶囊横幅外框
        self.main_frame = tk.Frame(
            self.win,
            bg="#1E293B",
            highlightthickness=1,
            highlightbackground="#F59E0B", # 温暖琥珀色边框
            padx=16,
            pady=6
        )
        self.main_frame.pack(fill="both", expand=True)

        # 1. 左侧发信人与类型标识
        sender_name = self.notice_data.get("senderName", "教师")
        notice_type = self.notice_data.get("noticeType", "课堂提醒")
        prefix_text = f"📌 [{notice_type}] {sender_name}老师："

        self.lbl_prefix = tk.Label(
            self.main_frame,
            text=prefix_text,
            font=("Microsoft YaHei", 13, "bold"),
            fg="#FBBF24", # 醒目亮金色
            bg="#1E293B"
        )
        self.lbl_prefix.pack(side="left", padx=(0, 12))

        # 2. 右侧操作区：倒计时标签 + 快速关闭按钮
        right_frame = tk.Frame(self.main_frame, bg="#1E293B")
        right_frame.pack(side="right", padx=(12, 0))

        self.lbl_countdown = tk.Label(
            right_frame,
            text=f"{self.remaining_sec}s",
            font=("Microsoft YaHei", 11, "bold"),
            fg="#94A3B8",
            bg="#334155",
            padx=10,
            pady=3
        )
        self.lbl_countdown.pack(side="left", padx=(0, 10))

        btn_close = tk.Label(
            right_frame,
            text="✕",
            font=("Arial", 14, "bold"),
            fg="#CBD5E1",
            bg="#1E293B",
            cursor="hand2",
            padx=6,
            pady=2
        )
        btn_close.pack(side="left")
        btn_close.bind("<Button-1>", lambda e: self.close())

        # 3. 中间静止正文呈现区 (静态大字清晰展示，不滚动，保证师生一眼看完)
        content = self.notice_data.get("content", "")
        # 根据文本长度自适应字号
        font_size = 14 if len(content) <= 60 else (12 if len(content) <= 120 else 11)

        self.lbl_content = tk.Label(
            self.main_frame,
            text=content,
            font=("Microsoft YaHei", font_size, "bold"),
            fg="#F8FAFC",
            bg="#1E293B",
            anchor="w",
            justify="left"
        )
        self.lbl_content.pack(side="left", fill="both", expand=True)

    def start_countdown(self):
        """倒计时关闭"""
        if self._is_closed:
            return
        if self.remaining_sec <= 0:
            self.close()
            return

        self.lbl_countdown.config(text=f"{self.remaining_sec}s")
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

        logger.info("顶部横幅通知已关闭 [NoticeId: %s]", self.notice_id)
        if self.on_dismiss:
            self.on_dismiss(self.notice_id)
