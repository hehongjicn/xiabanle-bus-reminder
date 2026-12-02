# -*- coding: utf-8 -*-
"""「下班咯」公交到站提醒（车来了实时数据 + Windows 桌面小窗）。"""

import json
import math
import os
import re
import shutil
import struct
import subprocess
import sys
import threading
import wave
from datetime import datetime
from pathlib import Path
from urllib.parse import urlencode
from urllib.request import Request, urlopen

APP_VERSION = "1.5"
FROZEN = getattr(sys, "frozen", False)
BUNDLE_DIR = Path(getattr(sys, "_MEIPASS", Path(__file__).resolve().parent))
APP_DIR = Path(sys.executable).resolve().parent if FROZEN else Path(__file__).resolve().parent
CONFIG_PATH = APP_DIR / "config.json"
WEB_PATH = BUNDLE_DIR / "web" / "index.html"
BUNDLE_CHIME = BUNDLE_DIR / "chime.wav"
CHIME_PATH = APP_DIR / "chime.wav"
LOG_PATH = APP_DIR / "run.log"

DEFAULT_CONFIG = {
    "city_id": "040",
    "city_name": "广州",
    "line_id": "020-80300-0",
    "line_name": "B30",
    "direction_name": "开往护林路总站",
    "station_id": "020-10044",
    "station_name": "广新路",
    "target_order": 18,
    "lat": 23.099196,
    "lng": 113.469046,
    "destination": "文冲（石化路南）",
    "launch_time": "17:30",
    "start_time": "17:45",
    "end_time": "18:00",
    "weekdays": [0, 1, 2, 3, 4],
    "selected_bus_id": "",
    "theme": "mono",
    "alert_minutes": 3,
    "poll_seconds": 30,
    "sound": True,
    "api_bases": [
        "https://ts-api.tundrey.com",
        "https://chelaile-api-server.vercel.app",
    ],
}

TIME_RE = re.compile(r"^([01]\d|2[0-3]):([0-5]\d)$")

# 可用的界面风格（与安卓版一一对应）
THEMES = ("neon", "sakura", "mint", "mono", "cute")
DEFAULT_THEME = "mono"
# 各风格的窗口底色（frameless 无边框时用作原生背景，避免边缘露白）
THEME_BG = {
    "neon": "#050A14",
    "sakura": "#100A18",
    "mint": "#04140F",
    "mono": "#0A0A0A",
    "cute": "#170D13",
}

READY = threading.Event()
_lock = threading.RLock()


def normalize_theme(value):
    """校验界面风格标识，非法值回落到默认风格。"""
    theme = str(value or "").strip().lower()
    return theme if theme in THEMES else DEFAULT_THEME


def log(message):
    try:
        with open(LOG_PATH, "a", encoding="utf-8") as fh:
            fh.write(f"[{datetime.now():%Y-%m-%d %H:%M:%S}] {message}\n")
    except Exception:
        pass


_SINGLE_INSTANCE_HANDLE = None


def acquire_single_instance():
    """防止开机启动与定时启动重复打开多个窗口。"""
    global _SINGLE_INSTANCE_HANDLE
    if os.name != "nt":
        return True
    try:
        import ctypes

        kernel32 = ctypes.windll.kernel32
        handle = kernel32.CreateMutexW(
            None, False, "Local\\XiabanleReminderSingleInstance"
        )
        if kernel32.GetLastError() == 183:  # ERROR_ALREADY_EXISTS
            try:
                kernel32.CloseHandle(handle)
            except Exception:
                pass
            return False
        _SINGLE_INSTANCE_HANDLE = handle
        return True
    except Exception as exc:
        log(f"单实例检测失败：{exc}")
        return True


def load_config():
    cfg = dict(DEFAULT_CONFIG)
    if CONFIG_PATH.exists():
        try:
            user_cfg = json.loads(CONFIG_PATH.read_text(encoding="utf-8"))
            if isinstance(user_cfg, dict):
                cfg.update(user_cfg)
        except Exception as exc:
            log(f"读取配置失败，使用默认配置：{exc}")
    cfg["theme"] = normalize_theme(cfg.get("theme"))
    return cfg


def save_config_file(cfg):
    CONFIG_PATH.write_text(
        json.dumps(cfg, ensure_ascii=False, indent=2), encoding="utf-8"
    )


def ensure_external_config():
    """EXE 首次运行时，把内置默认配置复制到 EXE 同目录。"""
    if CONFIG_PATH.exists():
        return
    src = BUNDLE_DIR / "config.json"
    if src.exists():
        try:
            shutil.copyfile(src, CONFIG_PATH)
            log("已创建默认配置文件")
        except Exception as exc:
            log(f"复制默认配置失败：{exc}")


def ensure_chime():
    """生成一个短促的两音提示音，避免依赖外部音频文件。"""
    if CHIME_PATH.exists():
        return
    if BUNDLE_CHIME.exists():
        try:
            shutil.copyfile(BUNDLE_CHIME, CHIME_PATH)
            return
        except Exception:
            pass
    try:
        rate = 22050
        duration = 1.15
        frames = bytearray()
        for i in range(int(rate * duration)):
            t = i / rate
            if 0.0 <= t < 0.34:
                freq, pos = 880.0, t
            elif 0.40 <= t < 0.95:
                freq, pos = 1174.66, t - 0.40
            else:
                freq, pos = None, 0.0
            if freq is None:
                value = 0
            else:
                fade_in = min(1.0, pos / 0.035)
                fade_out = min(1.0, max(0.0, (0.34 if freq == 880.0 else 0.55) - pos) / 0.12)
                env = max(0.0, min(fade_in, fade_out))
                value = int(12000 * env * math.sin(2 * math.pi * freq * pos))
            frames.extend(struct.pack("<h", value))
        with wave.open(str(CHIME_PATH), "wb") as wav:
            wav.setnchannels(1)
            wav.setsampwidth(2)
            wav.setframerate(rate)
            wav.writeframes(bytes(frames))
    except Exception as exc:
        log(f"生成提示音失败：{exc}")


def play_sound():
    try:
        if os.name != "nt":
            return
        import winsound

        ensure_chime()
        winsound.PlaySound(
            str(CHIME_PATH), winsound.SND_FILENAME | winsound.SND_ASYNC
        )
    except Exception as exc:
        log(f"播放提示音失败：{exc}")
        try:
            import winsound

            winsound.MessageBeep(winsound.MB_ICONEXCLAMATION)
        except Exception:
            pass


def show_popup(message):
    try:
        import ctypes

        mb_topmost = 0x00040000
        mb_set_foreground = 0x00010000
        mb_icon_info = 0x00000040
        ctypes.windll.user32.MessageBoxW(
            0, message, "下班咯 · 到站提醒", mb_topmost | mb_set_foreground | mb_icon_info
        )
    except Exception as exc:
        log(f"弹窗失败：{exc}")


def time_to_minutes(text):
    match = TIME_RE.match(str(text))
    if not match:
        return None
    return int(match.group(1)) * 60 + int(match.group(2))


def update_launch_time(time_text):
    """同步修改 Windows 计划任务里的每日启动时间。"""
    if os.name != "nt" or time_to_minutes(time_text) is None:
        return True, None
    today = datetime.now().strftime("%Y-%m-%d")
    boundary = f"{today}T{time_text}:00+08:00"
    script = (
        "$ErrorActionPreference='Stop'\n"
        "$t=Get-ScheduledTask -TaskName '下班咯' -ErrorAction Stop\n"
        "foreach($tr in $t.Triggers){\n"
        "  if($tr.PSObject.Properties.Name -contains 'DaysInterval'){\n"
        f"    $tr.StartBoundary='{boundary}'\n"
        "  }\n"
        "}\n"
        "Set-ScheduledTask -TaskName '下班咯' -Trigger $t.Triggers | Out-Null\n"
    )
    try:
        result = subprocess.run(
            [
                "powershell",
                "-NoProfile",
                "-NonInteractive",
                "-Command",
                script,
            ],
            capture_output=True,
            text=True,
            timeout=25,
        )
        if result.returncode != 0:
            detail = (result.stderr or result.stdout or "").strip().replace("\n", " ")[:200]
            return False, detail or "计划任务更新失败"
        return True, None
    except Exception as exc:
        return False, str(exc)


class Api:
    """暴露给前端 JavaScript 的接口，同时负责后台轮询。"""

    def __init__(self):
        self.cfg = load_config()
        self._window = None
        self.stop_event = threading.Event()
        self.buses = []
        self.status = "standby"
        self.error = None
        self.last_update = None
        self.alerted_today = set()
        self.alerted_date = None
        self._stations_cache = {}
        self._fit_height = 430  # 主界面自适应高度（收起设置面板时使用）

    # ---------------- JS API ----------------
    def ready(self):
        READY.set()
        log("前端已就绪")
        # 后台预取当前线路站点，避免打开设置时阻塞界面
        threading.Thread(target=self._prefetch_stations, daemon=True).start()

    def _prefetch_stations(self):
        """启动时后台预取当前线路站点，缓存结果。"""
        try:
            self.get_stations(self.cfg.get("line_id"), self.cfg.get("city_id"))
            log("当前线路站点预取完成")
        except Exception as exc:
            log(f"站点预取失败：{exc}")

    def get_status(self):
        with _lock:
            now = datetime.now()
            in_window = self._in_window(now)
            return {
                "version": APP_VERSION,
                "config": self.cfg,
                "now": now.strftime("%H:%M:%S"),
                "today": now.strftime("%Y-%m-%d"),
                "weekday": now.weekday(),
                "inWindow": in_window,
                "status": "monitoring" if in_window and not self.error else (
                    "error" if self.error else "standby"
                ),
                "error": self.error,
                "lastUpdate": self.last_update,
                "buses": list(self.buses),
                "message": self._status_message(in_window),
            }

    def refresh(self):
        status = self.fetch_and_update(force=True)
        return status

    def get_cities(self, keyword=""):
        """获取城市列表，按中文名或拼音在本地筛选。"""
        data = self._request_json("/v1/cities?hot_only=false")
        if not isinstance(data, dict) or "cities" not in data:
            return {"ok": False, "error": "城市列表获取失败，请稍后重试", "cities": []}
        kw = str(keyword or "").strip().lower()
        cities = []
        for item in data.get("cities", []):
            name = str(item.get("cityName") or "")
            pinyin = str(item.get("pinyin") or "")
            if kw and kw not in name.lower() and kw not in pinyin.lower():
                continue
            cities.append({
                "city_id": str(item.get("cityId") or ""),
                "city_name": name,
                "pinyin": pinyin,
                "hot": bool(item.get("hot")),
            })
        cities.sort(key=lambda c: (not c["hot"], c["pinyin"]))
        return {"ok": True, "cities": cities[:30]}

    def search_lines(self, keyword, city_id=None):
        """按线路名或站名搜索线路，返回线路与方向列表。"""
        keyword = str(keyword or "").strip()
        if not keyword:
            return {"ok": False, "error": "请输入线路名称或站名", "lines": []}
        city_id = str(city_id or self.cfg.get("city_id", "040"))
        query = urlencode({
            "city_id": city_id,
            "keyword": keyword,
        })
        data = self._request_json(f"/v1/search?{query}")
        if not isinstance(data, dict):
            return {"ok": False, "error": "线路搜索失败，请稍后重试", "lines": []}
        lines = []
        for item in data.get("lines", []):
            name = str(item.get("name") or "")
            number = str(item.get("lineNo") or "")
            title = name or number
            directions = item.get("directions") or []
            if not directions:
                directions = [{
                    "lineId": item.get("lineId"),
                    "direction": item.get("direction", 0),
                    "startSn": item.get("startSn", ""),
                    "endSn": item.get("endSn", ""),
                }]
            for d in directions:
                line_id = str(d.get("lineId") or "")
                if not line_id:
                    continue
                start_sn = str(d.get("startSn") or "")
                end_sn = str(d.get("endSn") or "")
                lines.append({
                    "line_id": line_id,
                    "line_name": title,
                    "direction": int(d.get("direction", 0) or 0),
                    "start_sn": start_sn,
                    "end_sn": end_sn,
                    "label": f"{title}｜{start_sn} → {end_sn}",
                })
        return {"ok": True, "lines": lines[:30]}

    def get_stations(self, line_id, city_id=None):
        """获取指定线路方向的完整站点列表。"""
        line_id = str(line_id or "").strip()
        if not line_id:
            return {"ok": False, "error": "请先选择线路", "stations": []}
        city_id = str(city_id or self.cfg.get("city_id", "040"))
        cache_key = f"{city_id}|{line_id}"
        if cache_key in self._stations_cache:
            return self._stations_cache[cache_key]
        query = urlencode({
            "city_id": city_id,
            "line_id": line_id,
        })
        data = self._request_json(f"/v1/lines/detail?{query}")
        if not isinstance(data, dict) or "stations" not in data:
            return {"ok": False, "error": "获取站点失败，请稍后重试", "stations": []}
        line = data.get("line") or {}
        stations = []
        for st in data.get("stations", []):
            try:
                stations.append({
                    "order": int(st.get("order", 0) or 0),
                    "station_id": str(st.get("sId") or ""),
                    "name": str(st.get("sn") or ""),
                    "lat": float(st.get("wgsLat") or 0),
                    "lng": float(st.get("wgsLng") or 0),
                })
            except Exception:
                continue
        stations.sort(key=lambda s: s["order"])
        result = {
            "ok": True,
            "line": {
                "line_id": str(line.get("lineId") or line_id),
                "line_name": str(line.get("name") or ""),
                "direction": int(line.get("direction", 0) or 0),
                "start_sn": str(line.get("startSn") or ""),
                "end_sn": str(line.get("endSn") or ""),
            },
            "stations": stations,
        }
        self._stations_cache[cache_key] = result
        return result

    def save_config(self, new_cfg):
        if not isinstance(new_cfg, dict):
            return {"ok": False, "error": "配置格式不正确"}
        cleaned = dict(self.cfg)
        old_launch = cleaned.get("launch_time")
        for key in DEFAULT_CONFIG:
            if key in new_cfg and key != "api_bases":
                cleaned[key] = new_cfg[key]
        if time_to_minutes(cleaned.get("start_time")) is None:
            return {"ok": False, "error": "监控开始时间格式应为 HH:MM"}
        if time_to_minutes(cleaned.get("end_time")) is None:
            return {"ok": False, "error": "监控结束时间格式应为 HH:MM"}
        if time_to_minutes(cleaned.get("launch_time", "17:30")) is None:
            return {"ok": False, "error": "启动时间格式应为 HH:MM"}
        try:
            cleaned["weekdays"] = sorted({int(x) for x in cleaned.get("weekdays", [])})
            cleaned["alert_minutes"] = max(1, min(60, int(cleaned.get("alert_minutes", 3))))
            cleaned["poll_seconds"] = max(10, min(300, int(cleaned.get("poll_seconds", 30))))
            cleaned["target_order"] = int(cleaned.get("target_order", 18))
            cleaned["lat"] = float(cleaned.get("lat", 23.099196))
            cleaned["lng"] = float(cleaned.get("lng", 113.469046))
            cleaned["sound"] = bool(cleaned.get("sound", True))
            cleaned["theme"] = normalize_theme(cleaned.get("theme"))
        except Exception as exc:
            return {"ok": False, "error": f"配置数值不正确：{exc}"}

        try:
            save_config_file(cleaned)
        except Exception as exc:
            return {"ok": False, "error": f"保存配置失败：{exc}"}

        self.cfg = cleaned
        self.alerted_today.clear()
        self.alerted_date = None
        self.error = None
        warning = None
        if cleaned.get("launch_time") != old_launch:
            ok, detail = update_launch_time(cleaned.get("launch_time"))
            if ok:
                log(f"定时启动时间已更新为 {cleaned.get('launch_time')}")
            else:
                warning = f"配置已保存，但更新定时启动失败：{detail}"
                log(warning)
        log("配置已更新")
        result = {"ok": True, "status": self.fetch_and_update(force=True)}
        if warning:
            result["warning"] = warning
        return result

    def test_alert(self):
        sample = {
            "busId": "test",
            "order": max(1, self.cfg.get("target_order", 18) - 1),
            "eta": {"travelTime": self.cfg.get("alert_minutes", 3) * 60},
        }
        self._trigger_alert(sample, test=True)
        return True

    def open_config(self):
        try:
            os.startfile(str(CONFIG_PATH))
            return True
        except Exception as exc:
            log(f"打开配置失败：{exc}")
            return False

    def fit_height(self, height):
        """按界面实际内容高度收缩窗口，去掉底部多余空白。"""
        try:
            if self._window is None:
                return False
            import webview

            try:
                target = int(round(float(height)))
            except (TypeError, ValueError):
                return False
            target = max(300, min(900, target))
            # 变化不明显时不调整，避免界面抖动
            if abs(target - self._fit_height) < 12:
                return False
            self._fit_height = target
            log(f"窗口高度自适应为 {target}")
            try:
                # 保持窗口底边位置不变，避免收缩后往上浮
                bottom = (self._window.y or 0) + (self._window.height or target)
                new_y = max(0, bottom - target)
                self._window.move(self._window.x or 0, new_y)
            except Exception:
                pass
            self._window.resize(440, target)
            return True
        except Exception as exc:
            log(f"自适应窗口高度失败：{exc}")
            return False

    def set_panel_expanded(self, expanded, content_height=None):
        """展开/收起设置面板时调整窗口高度，保持右下角位置。

        content_height 为设置面板展开后的实际内容高度，由前端测量传入，
        避免新增设置项后底部被截断。
        """
        try:
            if self._window is None:
                return False
            import webview

            width = 440
            if expanded:
                try:
                    target_height = int(round(float(content_height))) + 30
                except (TypeError, ValueError):
                    target_height = 920
                target_height = max(560, target_height)
            else:
                target_height = self._fit_height
            screens = webview.screens
            screen = screens[0] if screens else None
            height = min(target_height, max(400, screen.height - 60)) if screen else target_height
            if screen:
                self._window.move(
                    max(0, screen.width - width - 20),
                    max(0, screen.height - height - 20),
                )
            self._window.resize(width, height)
            return True
        except Exception as exc:
            log(f"调整窗口大小失败：{exc}")
            return False

    def select_bus(self, bus_id):
        """选择/取消选择要提醒的车辆。传空串清空选择。"""
        bus_id = str(bus_id or "").strip()
        self.cfg["selected_bus_id"] = bus_id
        save_config_file(self.cfg)
        self.alerted_today.clear()
        self.alerted_date = None
        log(f"提醒车辆已设为：{bus_id or '任意车'}")
        return {"ok": True, "status": self.get_status()}

    def set_theme(self, theme):
        """切换界面风格并保存，下次启动沿用。"""
        try:
            theme = normalize_theme(theme)
            self.cfg["theme"] = theme
            save_config_file(self.cfg)
            log(f"界面风格已切换为：{theme}")
            return {"ok": True, "theme": theme}
        except Exception as exc:
            log(f"保存界面风格失败：{exc}")
            return {"ok": False, "error": str(exc)}

    def minimize(self):
        """最小化窗口（无边框模式下由界面按钮调用）。"""
        try:
            if self._window is not None:
                self._window.minimize()
                return True
        except Exception:
            pass
        return False

    def quit(self):
        self.stop_event.set()
        try:
            if self._window is not None:
                self._window.destroy()
        except Exception:
            pass
        return True

    # ---------------- 轮询与数据 ----------------
    def _in_window(self, now=None):
        now = now or datetime.now()
        if now.weekday() not in self.cfg.get("weekdays", [0, 1, 2, 3, 4]):
            return False
        current = now.hour * 60 + now.minute
        start = time_to_minutes(self.cfg.get("start_time"))
        end = time_to_minutes(self.cfg.get("end_time"))
        if start is None or end is None:
            return False
        return start <= current <= end

    def _status_message(self, in_window):
        if self.error:
            return f"数据获取失败：{self.error}"
        if not in_window:
            return f"待机中 · 仅在 {self.cfg['start_time']}–{self.cfg['end_time']} 工作日提醒"
        if not self.buses:
            return "暂无车辆数据，正在重试…"
        return f"监控中 · 约 {self.cfg['alert_minutes']} 分钟时提醒"

    def _request_json(self, path):
        """请求数据接口，依次尝试主备地址；全部失败返回 None。"""
        last_error = None
        for base in self.cfg.get("api_bases", []):
            url = f"{str(base).rstrip('/')}{path}"
            try:
                req = Request(url, headers={"User-Agent": "B30-Desktop-Reminder/1.0"})
                with urlopen(req, timeout=12) as resp:
                    return json.loads(resp.read().decode("utf-8"))
            except Exception as exc:
                last_error = str(exc)
                log(f"接口 {base} 请求失败：{exc}")
        self._last_request_error = last_error
        return None

    def fetch_from_api(self):
        self._last_request_error = None
        params = {
            "city_id": self.cfg["city_id"],
            "line_id": self.cfg["line_id"],
            "target_order": self.cfg["target_order"],
            "station_id": self.cfg["station_id"],
            "lat": self.cfg["lat"],
            "lng": self.cfg["lng"],
        }
        data = self._request_json(f"/v1/lines/realtime?{urlencode(params)}")
        if isinstance(data, dict) and "buses" in data:
            return data
        raise RuntimeError(
            getattr(self, "_last_request_error", None) or "实时数据接口返回格式异常"
        )

    def _format_bus(self, bus):
        eta = bus.get("eta") or {}
        travel = int(eta.get("travelTime", -1) or -1)
        arrival_ms = eta.get("arrivalTime", -1)
        display = eta.get("displayTime")
        if not display and isinstance(arrival_ms, (int, float)) and arrival_ms > 0:
            display = datetime.fromtimestamp(arrival_ms / 1000).strftime("%H:%M")
        order = int(bus.get("order", 0) or 0)
        stops_away = max(0, int(self.cfg.get("target_order", 18)) - order)
        if travel > 0:
            eta_minutes = max(1, int(round(travel / 60.0)))
            eta_text = f"约 {eta_minutes} 分钟"
        else:
            eta_minutes = None
            eta_text = "暂无预测"
        return {
            "busId": bus.get("busId", ""),
            "order": order,
            "stopsAway": stops_away,
            "travelTime": travel,
            "etaMinutes": eta_minutes,
            "etaText": eta_text,
            "arrivalTime": display or "--:--",
            "capacity": int(bus.get("capacity", 0) or 0),
            "licence": bus.get("licence", ""),
        }

    def fetch_and_update(self, force=False):
        in_window = self._in_window()
        if not force and not in_window:
            with _lock:
                self.status = "standby"
                self.error = None
            return self.get_status()

        try:
            data = self.fetch_from_api()
            raw_buses = data.get("buses", [])
            formatted = []
            for bus in raw_buses:
                order = int(bus.get("order", 0) or 0)
                if order > int(self.cfg.get("target_order", 18)):
                    continue
                eta = bus.get("eta") or {}
                travel = int(eta.get("travelTime", -1) or -1)
                if travel == 0:
                    continue
                formatted.append(self._format_bus(bus))
            formatted.sort(
                key=lambda item: (
                    item["travelTime"] if item["travelTime"] > 0 else 10**9,
                    item["stopsAway"],
                )
            )
            with _lock:
                self.buses = formatted[:5]
                self.status = "monitoring" if in_window else "preview"
                self.error = None
                self.last_update = datetime.now().strftime("%H:%M:%S")
            log(f"刷新成功，车辆数 {len(formatted)}")
            if in_window:
                self._alert_if_needed()
        except Exception as exc:
            with _lock:
                self.error = str(exc)
                self.status = "error"
                self.last_update = datetime.now().strftime("%H:%M:%S")
            log(f"刷新失败：{exc}")
        return self.get_status()

    def _alert_if_needed(self):
        today = datetime.now().strftime("%Y-%m-%d")
        if self.alerted_date != today:
            self.alerted_date = today
            self.alerted_today.clear()
        threshold = max(1, int(self.cfg.get("alert_minutes", 3))) * 60
        with _lock:
            buses = list(self.buses)
        selected = (self.cfg.get("selected_bus_id") or "").strip()
        # 选中的车若已不在实时列表（跑过去了），自动回退为任意车提醒，避免漏报
        if selected and not any((b.get("busId") or "") == selected for b in buses):
            log(f"选中的车辆 {selected} 已不在列表，回退为任意车提醒")
            self.cfg["selected_bus_id"] = ""
            selected = ""
        for bus in buses:
            key = bus.get("busId") or f"{bus.get('order')}-{bus.get('arrivalTime')}"
            if selected and key != selected:
                continue
            travel = bus.get("travelTime", -1)
            if not isinstance(travel, int) or travel <= 0 or travel > threshold:
                continue
            if key in self.alerted_today:
                continue
            self.alerted_today.add(key)
            raw = {
                "busId": key,
                "order": bus.get("order"),
                "eta": {
                    "travelTime": travel,
                    "displayTime": bus.get("arrivalTime"),
                },
            }
            self._trigger_alert(raw)
            break

    def _trigger_alert(self, bus, test=False):
        eta = bus.get("eta") or {}
        travel = int(eta.get("travelTime", -1) or -1)
        minutes = max(1, int(round(travel / 60.0))) if travel > 0 else self.cfg.get("alert_minutes", 3)
        arrival = eta.get("displayTime") or "预计几分钟后"
        order = int(bus.get("order", 0) or 0)
        stops = max(0, int(self.cfg.get("target_order", 18)) - order)
        stop_text = f"，还有约 {stops} 站" if stops > 0 else ""
        prefix = "【测试提醒】" if test else ""
        message = (
            f"{prefix}{self.cfg.get('line_name', '公交')} 快到「{self.cfg['station_name']}」了！\n\n"
            f"预计 {minutes} 分钟后到站（{arrival}）{stop_text}\n"
            f"方向：{self.cfg.get('direction_name', '')}\n"
            f"下车站点：{self.cfg.get('destination', '')}"
        )
        log(f"触发提醒：{message.replace(chr(10), ' / ')}")
        if self.cfg.get("sound", True):
            threading.Thread(target=play_sound, daemon=True).start()
        threading.Thread(target=show_popup, args=(message,), daemon=True).start()


def poll_loop(api):
    READY.wait()
    log("后台轮询已启动")
    while not api.stop_event.is_set():
        api.fetch_and_update()
        interval = max(10, min(300, int(api.cfg.get("poll_seconds", 30))))
        api.stop_event.wait(interval)


def main():
    ensure_external_config()
    if "--selftest" in sys.argv:
        api = Api()
        result = api.fetch_and_update(force=True)
        print(json.dumps(result, ensure_ascii=False, indent=2))
        return

    if not acquire_single_instance():
        log("已有实例在运行，本次启动退出")
        return

    api = Api()

    import webview

    # 启动即按已保存的风格渲染，避免先闪一下默认配色：
    # 通过 URL hash 把主题带进页面，首帧之前就套用好。
    theme = normalize_theme(api.cfg.get("theme"))

    screens = webview.screens
    screen = screens[0] if screens else None
    pos_x = max(0, screen.width - 460) if screen else None
    pos_y = max(0, screen.height - 460) if screen else None

    window = webview.create_window(
        title=f"下班咯 · 到站提醒 v{APP_VERSION}",
        url=f"{WEB_PATH.as_uri()}#theme={theme}",
        js_api=api,
        width=440,
        height=430,
        x=pos_x,
        y=pos_y,
        min_size=(380, 300),
        on_top=True,
        resizable=False,
        frameless=True,
        draggable=True,
        background_color=THEME_BG.get(theme, THEME_BG[DEFAULT_THEME]),
    )
    api._window = window

    def on_start():
        threading.Thread(target=poll_loop, args=(api,), daemon=True).start()

    try:
        webview.start(func=on_start, debug=False)
    finally:
        api.stop_event.set()
        log("程序退出")


if __name__ == "__main__":
    main()
