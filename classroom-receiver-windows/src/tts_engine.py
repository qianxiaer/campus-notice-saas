# -*- coding: utf-8 -*-
"""
Windows 原生普通话语音合成 (TTS) 引擎
基于微软 SAPI.SpVoice，零重量级依赖，支持异步播放与即时打断。
"""
import threading
import logging

logger = logging.getLogger("TTSEngine")

class TTSEngine:
    def __init__(self):
        self._current_thread = None
        self._stop_event = threading.Event()
        self._lock = threading.Lock()

    def speak(self, text: str, volume: int = 100, rate: int = 0):
        """
        异步朗读普通话文本
        :param text: 待播报文本
        :param volume: 音量 (0-100)
        :param rate: 语速 (-10 到 10，0为标准)
        """
        if not text or not text.strip():
            return

        self.stop()

        with self._lock:
            self._stop_event.clear()
            self._current_thread = threading.Thread(
                target=self._worker,
                args=(text, volume, rate),
                daemon=True,
                name="SAPI-TTS-Worker"
            )
            self._current_thread.start()

    def stop(self):
        """
        立即打断并停止当前语音朗读
        """
        with self._lock:
            self._stop_event.set()

    def _worker(self, text: str, volume: int, rate: int):
        try:
            import pythoncom
            import win32com.client

            pythoncom.CoInitialize()
            try:
                voice = win32com.client.Dispatch("SAPI.SpVoice")
                voice.Volume = max(0, min(100, volume))
                voice.Rate = max(-10, min(10, rate))

                # SVSFlagsAsync = 1
                # 使用异步标志，然后循环轮询以便随时响应打断
                SVSFlagsAsync = 1
                SVSFPurgeBeforeSpeak = 2

                # 优先清空之前残留并异步播放
                voice.Speak(text, SVSFlagsAsync | SVSFPurgeBeforeSpeak)

                # 等待播报结束或被外部打断
                while voice.Status.RunningState != 1:  # 1 表示 SRSEIsDone
                    if self._stop_event.is_set():
                        voice.Speak("", SVSFPurgeBeforeSpeak)  # 终止当前发音
                        logger.info("语音播报已被手动打断")
                        break
                    pythoncom.PumpWaitingMessages()
                    import time
                    time.sleep(0.05)

                logger.info("语音播报已完成: %s", text[:20])
            finally:
                pythoncom.CoUninitialize()
        except Exception as e:
            logger.error("SAPI.SpVoice 语音播放异常: %s", e)

tts_engine = TTSEngine()
