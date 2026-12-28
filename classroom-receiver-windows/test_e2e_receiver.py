# -*- coding: utf-8 -*-
"""
端到端协议与双模式投送链路自动化测试
"""
import time
import json
import urllib.request
import websocket

SERVER_WS = "ws://127.0.0.1:8080/ws/device"
SERVER_HTTP = "http://127.0.0.1:8080"
DEVICE_UUID = "DEVICE-DEMO-UUID-6-4"

received_messages = []

def on_message(ws, msg):
    print(f"[WS 接收] {msg}")
    data = json.loads(msg)
    received_messages.append(data)
    action = data.get("action")
    if action == "SHOW_NOTICE":
        notice_id = data.get("noticeId")
        mode = data.get("displayMode")
        print(f"--> 收到大屏弹窗信令 [NoticeId: {notice_id}, 模式: {mode}]，模拟展示完成并回传 ACK...")
        ack_msg = {
            "action": "ACK",
            "deviceUuid": DEVICE_UUID,
            "noticeId": notice_id,
            "status": "DISPLAYED"
        }
        ws.send(json.dumps(ack_msg))
        print(f"<-- ACK 回传完毕 [NoticeId: {notice_id}]")

def on_open(ws):
    print("[WS 连接] 已连接，发送 AUTH 鉴权报文...")
    auth_msg = {
        "action": "AUTH",
        "deviceUuid": DEVICE_UUID
    }
    ws.send(json.dumps(auth_msg))

def run_ws():
    ws = websocket.WebSocketApp(SERVER_WS, on_open=on_open, on_message=on_message)
    ws.run_forever()

if __name__ == "__main__":
    import threading
    t = threading.Thread(target=run_ws, daemon=True)
    t.start()

    time.sleep(1.5)
    print("=== 1. 验证 AUTH 认证 ===")
    assert any(m.get("action") == "AUTH_SUCCESS" for m in received_messages), "AUTH 未成功"
    print(">>> AUTH 鉴权通过！")

    # 登录校管理员获取 Token 发信
    login_req = urllib.request.Request(
        f"{SERVER_HTTP}/api/auth/login",
        data=json.dumps({"username": "admin_sunshine", "password": "123456"}).encode(),
        headers={"Content-Type": "application/json"}
    )
    with urllib.request.urlopen(login_req) as resp:
        login_res = json.loads(resp.read().decode())
        token = login_res["data"]["token"]
    print(">>> 获取校管理员 Token 成功")

    headers = {
        "Content-Type": "application/json",
        "Authorization": f"Bearer {token}"
    }

    # 测试一：全屏强提醒模式
    print("\n=== 2. 测试全屏强提醒模式 (FULLSCREEN) ===")
    send_payload_1 = {
        "schoolId": 1,
        "teacherId": 1,
        "teacherName": "张老师",
        "noticeType": "加急演练",
        "displayMode": "FULLSCREEN",
        "classIds": [101],
        "content": "【全屏置顶】防空演练预警，请全体同学带好毛巾，班长组织列队！",
        "ttsEnabled": 1,
        "durationSec": 15
    }
    req1 = urllib.request.Request(
        f"{SERVER_HTTP}/api/teacher/notice/send",
        data=json.dumps(send_payload_1).encode(),
        headers=headers
    )
    with urllib.request.urlopen(req1) as resp:
        res1 = json.loads(resp.read().decode())
        notice_id_1 = res1["data"]["id"]
        print(f">>> 全屏通知投送成功 [NoticeId: {notice_id_1}]")

    time.sleep(2)

    # 验证 notice_id_1 是否收到且包含 displayMode == 'FULLSCREEN'
    msg1 = next((m for m in received_messages if m.get("noticeId") == notice_id_1), None)
    assert msg1 is not None, "未收到全屏通知信令"
    assert msg1.get("displayMode") == "FULLSCREEN", f"displayMode 不符合预期: {msg1.get('displayMode')}"
    print(f">>> 全屏信令验证无误 [模式: {msg1.get('displayMode')}]")

    # 查询详情检查 ACK 状态
    detail_req1 = urllib.request.Request(f"{SERVER_HTTP}/api/teacher/notice/{notice_id_1}", headers=headers)
    with urllib.request.urlopen(detail_req1) as resp:
        detail_res1 = json.loads(resp.read().decode())
        displayed_count = detail_res1["data"]["displayedCount"]
        print(f">>> 全屏通知 ACK 回执状态: {displayed_count}/1 间大屏已展示")
        assert displayed_count == 1, "全屏通知 ACK 未变成 DISPLAYED"

    # 测试二：屏幕顶部静止横幅模式
    print("\n=== 3. 测试屏幕顶部静止横幅模式 (BANNER) ===")
    send_payload_2 = {
        "schoolId": 1,
        "teacherId": 1,
        "teacherName": "李老师",
        "noticeType": "课堂提醒",
        "displayMode": "BANNER",
        "classIds": [101],
        "content": "【免打扰横幅】下节体育课在操场集合，请大家提前装满水杯并换好运动鞋。",
        "ttsEnabled": 1,
        "durationSec": 10
    }
    req2 = urllib.request.Request(
        f"{SERVER_HTTP}/api/teacher/notice/send",
        data=json.dumps(send_payload_2).encode(),
        headers=headers
    )
    with urllib.request.urlopen(req2) as resp:
        res2 = json.loads(resp.read().decode())
        notice_id_2 = res2["data"]["id"]
        print(f">>> 顶部横幅通知投送成功 [NoticeId: {notice_id_2}]")

    time.sleep(2)

    msg2 = next((m for m in received_messages if m.get("noticeId") == notice_id_2), None)
    assert msg2 is not None, "未收到顶部横幅通知信令"
    assert msg2.get("displayMode") == "BANNER", f"displayMode 不符合预期: {msg2.get('displayMode')}"
    print(f">>> 顶部横幅信令验证无误 [模式: {msg2.get('displayMode')}]")

    # 查询详情检查 ACK 状态
    detail_req2 = urllib.request.Request(f"{SERVER_HTTP}/api/teacher/notice/{notice_id_2}", headers=headers)
    with urllib.request.urlopen(detail_req2) as resp:
        detail_res2 = json.loads(resp.read().decode())
        displayed_count2 = detail_res2["data"]["displayedCount"]
        print(f">>> 顶部横幅通知 ACK 回执状态: {displayed_count2}/1 间大屏已展示")
        assert displayed_count2 == 1, "横幅通知 ACK 未变成 DISPLAYED"

    print("\n[SUCCESS] 双弹窗模式 (FULLSCREEN / BANNER) 端到端全链路闭环测试全部通过！")
