# -*- coding: utf-8 -*-
"""
大屏客户端主控看板与免配置配对向导界面
特性：
- 启动默认弹出，醒目显示 6 位免配置配对码与当前班级绑定状态
- 集成开机自启复选框（首次运行默认勾选）
- 提供一键测试弹窗与刷新配对码
- 窗口关闭协议自动收纳至系统托盘继续守护
"""
import tkinter as tk
from tkinter import ttk, messagebox
import logging
from config_store import config_store
import autostart

logger = logging.getLogger("PairGuide")

class PairGuideWindow:
    def __init__(self, master, on_refresh_code=None, on_test_notice=None):
        self.master = master
        self.on_refresh_code = on_refresh_code
        self.on_test_notice = on_test_notice
        self.win = tk.Toplevel(master)
        self.setup_window()
        self.build_ui()

    def setup_window(self):
        self.win.title("智慧校园大屏协同接收端 - 设备主控看板")
        self.win.configure(bg="#0F172A")
        self.win.resizable(False, False)

        # 拦截点击右上角 X 号：默认隐藏到托盘后台守护，防止被误退出
        self.win.protocol("WM_DELETE_WINDOW", self.hide_to_tray)

        screen_w = self.win.winfo_screenwidth()
        screen_h = self.win.winfo_screenheight()
        win_w, win_h = 580, 560
        pos_x = (screen_w - win_w) // 2
        pos_y = (screen_h - win_h) // 2
        self.win.geometry(f"{win_w}x{win_h}+{pos_x}+{pos_y}")
        # 置顶并获得焦点
        self.win.attributes("-topmost", True)
        self.win.after(200, lambda: self.win.attributes("-topmost", False))
        self.win.focus_force()

    def build_ui(self):
        # 1. 顶部 Header
        header = tk.Frame(self.win, bg="#0F172A", pady=12)
        header.pack(fill="x")

        icon_lbl = tk.Label(
            header,
            text="🏫 智慧校园大屏协同客户端",
            font=("Microsoft YaHei", 18, "bold"),
            fg="#38BDF8",
            bg="#0F172A"
        )
        icon_lbl.pack()

        self.lbl_server = tk.Label(
            header,
            text=f"云端中台: 43.180.203.248:18080 (🟢 守护连接中)",
            font=("Microsoft YaHei", 10),
            fg="#94A3B8",
            bg="#0F172A",
            pady=3
        )
        self.lbl_server.pack()

        # 2. 6位配对码大字卡片
        code_card = tk.Frame(self.win, bg="#1E293B", padx=30, pady=20, highlightthickness=1, highlightbackground="#334155")
        code_card.pack(fill="x", padx=35, pady=8)

        card_title = tk.Label(code_card, text="大屏 6 位免配置配对码", font=("Microsoft YaHei", 11), fg="#94A3B8", bg="#1E293B")
        card_title.pack()

        is_already_paired = config_store.get("is_paired", False)
        pair_code = "已激活绑定" if is_already_paired else (config_store.get("pair_code") or "682910")
        self.lbl_code = tk.Label(
            code_card,
            text=pair_code,
            font=("Microsoft YaHei", 30, "bold") if is_already_paired else ("Consolas", 42, "bold"),
            fg="#10B981" if is_already_paired else "#F59E0B",
            bg="#1E293B",
            pady=8
        )
        self.lbl_code.pack()

        uuid_text = f"设备识别码: {config_store.get('device_uuid', '')}"
        self.lbl_uuid = tk.Label(code_card, text=uuid_text, font=("Consolas", 10), fg="#64748B", bg="#1E293B")
        self.lbl_uuid.pack()

        # 3. 教室与班级绑定状态
        status_frame = tk.Frame(self.win, bg="#0F172A", pady=6)
        status_frame.pack(fill="x", padx=35)

        is_paired = config_store.get("is_paired", False)
        room_name = config_store.get("room_name", "多媒体教室主屏")
        class_name = config_store.get("current_class_name", "未绑定班级")

        self.lbl_status = tk.Label(
            status_frame,
            text=f"大屏状态: {'🟢 已绑定班级 (随时就绪)' if is_paired else '⏳ 待管理员激活绑定'}",
            font=("Microsoft YaHei", 11, "bold"),
            fg="#10B981" if is_paired else "#EAB308",
            bg="#0F172A"
        )
        self.lbl_status.pack(anchor="w")

        self.lbl_info = tk.Label(
            status_frame,
            text=f"所在教室: {room_name}    |    服务班级: {class_name}",
            font=("Microsoft YaHei", 10),
            fg="#94A3B8",
            bg="#0F172A",
            pady=4
        )
        self.lbl_info.pack(anchor="w")

        # 4. 开机自启动设置卡片
        setting_card = tk.Frame(self.win, bg="#1E293B", padx=20, pady=12, highlightthickness=1, highlightbackground="#334155")
        setting_card.pack(fill="x", padx=35, pady=8)

        self.autostart_var = tk.BooleanVar(value=autostart.is_autostart_enabled())
        self.chk_autostart = tk.Checkbutton(
            setting_card,
            text=" 开机自动启动大屏客户端（建议保持勾选）",
            font=("Microsoft YaHei", 10, "bold"),
            variable=self.autostart_var,
            onvalue=True,
            offvalue=False,
            fg="#F8FAFC",
            bg="#1E293B",
            activebackground="#1E293B",
            activeforeground="#38BDF8",
            selectcolor="#0F172A",
            command=self._on_toggle_autostart
        )
        self.chk_autostart.pack(anchor="w")

        self.lbl_autostart_tip = tk.Label(
            setting_card,
            text="开机自启已生效：班级大屏上电后将自动运行接收广播与通知",
            font=("Microsoft YaHei", 9),
            fg="#10B981" if self.autostart_var.get() else "#94A3B8",
            bg="#1E293B",
            pady=2
        )
        self.lbl_autostart_tip.pack(anchor="w", padx=22)

        # 5. 底部操作按钮
        btn_frame = tk.Frame(self.win, bg="#0F172A", pady=15)
        btn_frame.pack(fill="x", padx=35)

        btn_refresh = tk.Button(
            btn_frame,
            text="🔄 刷新配对码",
            font=("Microsoft YaHei", 10),
            fg="#FFFFFF",
            bg="#2563EB",
            relief="flat",
            padx=14,
            pady=6,
            cursor="hand2",
            command=self._refresh
        )
        btn_refresh.pack(side="left")

        if self.on_test_notice:
            btn_test = tk.Button(
                btn_frame,
                text="🔔 测弹窗",
                font=("Microsoft YaHei", 10),
                fg="#F8FAFC",
                bg="#0D9488",
                relief="flat",
                padx=12,
                pady=6,
                cursor="hand2",
                command=self.on_test_notice
            )
            btn_test.pack(side="left", padx=10)

        btn_hide = tk.Button(
            btn_frame,
            text="📥 隐藏到托盘守护",
            font=("Microsoft YaHei", 10),
            fg="#CBD5E1",
            bg="#334155",
            relief="flat",
            padx=16,
            pady=6,
            cursor="hand2",
            command=self.hide_to_tray
        )
        btn_hide.pack(side="right")

    def _on_toggle_autostart(self):
        enabled = self.autostart_var.get()
        success = autostart.set_autostart(enabled)
        if success:
            if enabled:
                self.lbl_autostart_tip.config(text="开机自启已生效：班级大屏上电后将自动运行接收广播", fg="#10B981")
            else:
                self.lbl_autostart_tip.config(text="已取消开机自启：大屏开机后需手动双击启动", fg="#F59E0B")
        else:
            messagebox.showwarning("提示", "修改开机自启动设置失败，请检查安全软件权限。")
            self.autostart_var.set(not enabled)

    def _refresh(self):
        if self.on_refresh_code:
            new_code = self.on_refresh_code()
            if new_code:
                self.lbl_code.config(text=new_code)

    def hide_to_tray(self):
        """最小化隐藏窗口至后台托盘"""
        self.win.withdraw()

    def show_window(self):
        """从托盘重新唤起显示"""
        self.win.deiconify()
        self.win.lift()
        self.win.attributes("-topmost", True)
        self.win.after(200, lambda: self.win.attributes("-topmost", False))
        self.win.focus_force()

    def update_server_status(self, is_online: bool):
        st = "🟢 正常在线" if is_online else "🔴 连接重试中"
        self.lbl_server.config(text=f"云端中台: 43.180.203.248:18080 ({st})")

    def update_code(self, code: str):
        self.lbl_code.config(text=code)

    def update_status(self, is_paired: bool, room_name: str, class_name: str):
        self.lbl_status.config(
            text=f"大屏状态: {'🟢 已绑定班级 (随时就绪)' if is_paired else '⏳ 待管理员激活绑定'}",
            fg="#10B981" if is_paired else "#EAB308"
        )
        self.lbl_info.config(text=f"所在教室: {room_name}    |    服务班级: {class_name}")
        if is_paired:
            self.lbl_code.config(text="已激活绑定", fg="#10B981", font=("Microsoft YaHei", 30, "bold"))
