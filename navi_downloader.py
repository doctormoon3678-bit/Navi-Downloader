#!/usr/bin/env python3
"""
Navi Downloader - 아이나비 & 아틀란 통합 내비게이션 맵 다운로더
"""

import os
import re
import io
import sys
import struct
import tempfile
import threading
import zipfile
import time
import math
import xml.etree.ElementTree as ET
from concurrent.futures import ThreadPoolExecutor, as_completed
from urllib.request import urlopen, Request
from urllib.parse import quote
from urllib.error import URLError, HTTPError
from dataclasses import dataclass, field
from typing import Optional
from datetime import datetime

try:
    import requests
except ImportError:
    print("requests 패키지가 필요합니다: pip install requests")
    sys.exit(1)

try:
    import customtkinter as ctk
    from customtkinter import CTkImage
except ImportError:
    print("customtkinter 패키지가 필요합니다: pip install customtkinter")
    sys.exit(1)

try:
    from PIL import Image, ImageDraw, ImageFilter, ImageFont
    HAS_PIL = True
except ImportError:
    HAS_PIL = False

# ═══════════════════════════════════════════════════════════════
# Color Palette & Theme
# ═══════════════════════════════════════════════════════════════
COLORS = {
    "bg_dark": "#0f0f1a",
    "bg_card": "#1a1a2e",
    "bg_card_hover": "#222240",
    "bg_input": "#16162b",
    "accent_blue": "#4f7cff",
    "accent_blue_hover": "#6b93ff",
    "accent_purple": "#7c5cff",
    "accent_green": "#00d68f",
    "accent_green_hover": "#00f0a0",
    "accent_red": "#ff5c5c",
    "accent_orange": "#ff9f43",
    "text_primary": "#e8e8f0",
    "text_secondary": "#8888a8",
    "text_dim": "#555570",
    "border": "#2a2a45",
    "border_focus": "#4f7cff",
    "progress_bg": "#1e1e3a",
    "progress_glow": "#4f7cff33",
    "tab_active": "#4f7cff",
    "tab_inactive": "#2a2a45",
    "gradient_start": "#1a1a3e",
    "gradient_end": "#0f0f1a",
    "glass": "#ffffff08",
    "glass_border": "#ffffff15",
    "shadow": "#00000040",
}

# ═══════════════════════════════════════════════════════════════
# iNavi Constants
# ═══════════════════════════════════════════════════════════════
INAVI_VERLIST_URL = "http://www.inavi.com/_Menu/iNaviManager/Note/GetVerList.asp"
INAVI_ARCAS_URL = "http://www.inavi.com/_Menu/iNaviManager/_Arcas"
INAVI_CDN_BASE = "http://dn.cdn1.inavi.com/_IDNS_Data"
INAVI_IMG_BASE = "http://img.inavi.com/Images/product/manager/"

INAVI_POST_PARAMS = {
    "Type": "4369EA1CF15BEEAA0402F7",
    "UserID": "",
    "AgentFlag": "9B2BC0AFBE873F817F7531FD9658C7D993ACBC91F5A1",
    "MemberCode": "8A6BCE9DB508F0A6EE6374",
    "AppVersion": "",
    "AppBuildVersion": "",
}

INAVI_MODELS = [
    "INAVI_M1", "INAVI_GX", "INAVI_ES300", "INAVI_TZ", "INAVI_TZ_KTW",
    "INAVI_LE", "INAVI_AE", "INAVI_AL", "INAVI_AP", "INAVI_TZS",
    "INAVI_G3", "INAVI_AEPLUS", "INAVI_APPLUS", "INAVI_ST100",
    "INAVI_TX_NTS", "INAVI_ES500", "INAVI_TX_S1", "INAVI_ST1008",
    "INAVI_AP200", "INAVI_ST100REV", "INAVI_NE1000", "INAVI_TX_KT",
    "INAVI_ST200", "INAVI_ST2008", "INAVI_RiderS", "INAVI_AP500",
    "INAVI_NS8", "INAVI_NP500", "INAVI_BIT", "INAVI_EX", "INAVI_UX",
    "INAVI_NP500D", "INAVI_KP700R", "INAVI_K3P", "INAVI_R1",
    "INAVI_KE100", "INAVI_KL100", "INAVI_KP100", "INAVI_TX",
    "INAVI_R100", "INAVI_R1007", "INAVI_K9W", "INAVI_K9A",
    "INAVI_SMART_A", "INAVI_SMART_S", "INAVI_R100a_7", "INAVI_R100a_8",
    "INAVI_KL500", "INAVI_KP500", "INAVI_RS", "INAVI_K11", "INAVI_R11",
    "INAVI_MACH2AIR", "INAVI_KP700", "INAVI_CUBE", "INAVI_MACH2",
    "INAVI_RSPLUS", "INAVI_UXUTIS_BTOB", "INAVI_R900", "INAVI_KP900",
    "INAVI_KP800", "INAVI_A8000", "INAVI_X1", "INAVI_X100",
    "INAVI_M100", "INAVI_X1CUBE", "INAVI_X1DASH", "INAVI_M300",
    "INAVI_X1PLUS", "INAVI_LS300T", "INAVI_LS300", "INAVI_LB300",
    "INAVI_X3", "INAVI_MXC", "INAVI_LS300T_LITE", "INAVI_I5",
    "INAVI_X3CUBE", "INAVI_M500", "INAVI_LS500T", "INAVI_LS500",
    "INAVI_X3CUBE_F", "INAVI_X1DASH_PLUS", "INAVI_I5_CUBE_FORD",
    "INAVI_MAN_AVN", "INAVI_LS700", "INAVI_V9", "INAVI_M800",
    "INAVI_LS800T", "INAVI_STK", "INAVI_M3000", "INAVI_LS900",
    "INAVI_M1000", "INAVI_LS1000T", "INAVI_V10",
]

INAVI_3RD_PARTY = [
    "ONX310", "ONX510", "ONB300", "ONBIP5000", "ONBM150",
    "ONM420", "ONM430", "ONM4300", "ONM450", "ONM4500",
    "ONM490", "ONM495", "ONM4650_M4655", "ONSC8000", "ONLPH1000",
    "ONM3", "ACEPLUS", "B300", "ES100", "ES100PLUS", "ES200",
    "G1PLUS", "PROPLUS", "UPPLUS", "SMART", "STAR", "PRO3",
    "MOBIONE", "MUTO7", "N110", "NOVOGO", "LUXIAN", "SEN100",
    "UBISTAR", "T300", "T500", "HN2300", "HN2700", "HN3000",
    "HN3300", "SHERPA",
]

# ═══════════════════════════════════════════════════════════════
# Atlan Constants
# ═══════════════════════════════════════════════════════════════
ATLAN_CONF_URL = "http://aumapp.atlan.co.kr/aum_ver01/adt_conf.asp"
ATLAN_IMG_URL = "http://img.atlan.co.kr/_img/desktop_model/{dtype}.bmp"
ATLAN_LATEST_REF = "Finedrive-Q100BLACK"
ATLAN_FIXED_ID = "ATLAN_DL"

ATLAN_DEVICES = [
    "Finedrive-Q100BLACK", "Finedrive-Q100", "Finedrive-Q90",
    "Finedrive-Q80", "Finedrive-Q70", "Finedrive-Q60",
    "Finedrive-Q50", "Finedrive-Q500", "Finedrive-Q400",
    "Finedrive-Q300", "Finedrive-Q200", "Finedrive-LQ500",
    "Finedrive-LQ400", "Finedrive-LQ300", "Finedrive-LQ200",
    "Finedrive-LQ100", "Finedrive-iQ3D", "Finedrive-iQ3DPLUS",
    "Thinkware-iNAVI", "Thinkware-S100", "Thinkware-S200",
    "Atlan5-BIC", "Atlan5-DAT", "Atlan5-FIN", "Atlan5-KAT",
    "Atlan5-MND", "Atlan5-RGN", "Atlan5-TAE", "Atlan5-THK",
]

# ═══════════════════════════════════════════════════════════════
# Utility Functions
# ═══════════════════════════════════════════════════════════════

def sanitize_folder_name(name: str) -> str:
    return re.sub(r'[\\/:*?"<>|]', '_', name)


def decode_bmp_bytes(data: bytes):
    if not HAS_PIL:
        return None
    try:
        img = Image.open(io.BytesIO(data))
        return img.convert("RGBA")
    except Exception:
        return None


# ═══════════════════════════════════════════════════════════════
# iNavi API
# ═══════════════════════════════════════════════════════════════

def inavi_fetch_versions(model_code: str) -> list:
    params = dict(INAVI_POST_PARAMS)
    params["ProductCode"] = model_code
    try:
        resp = requests.post(INAVI_VERLIST_URL, data=params, timeout=15)
        resp.raise_for_status()
        root = ET.fromstring(resp.text)
        versions = []
        for navi in root.findall(".//Navi"):
            sv = navi.get("ServiceVersion", "")
            mem = navi.get("Memory", "")
            if sv:
                versions.append({"ServiceVersion": sv, "Memory": mem, "raw": navi.attrib})
        return sorted(versions, key=lambda v: v["ServiceVersion"], reverse=True)
    except Exception as e:
        return [{"error": str(e)}]


def inavi_fetch_xml_list(model_code: str, service_version: str, memory: str = "8192") -> list:
    url = f"{INAVI_ARCAS_URL}/Intergration_XmlList.xml"
    try:
        resp = requests.get(url, timeout=15)
        resp.raise_for_status()
        root = ET.fromstring(resp.text)
        entries = []
        for navi in root.findall(f".//Navi[@PDAType='{model_code}']"):
            for ds in navi.findall(".//DataSet") + navi.findall(".//AppSet"):
                entry = {
                    "VersionPath": ds.get("VersionPath", ""),
                    "FilePath": ds.get("FilePath", ""),
                    "FileName": ds.get("FileName", ""),
                    "ExtractPath": ds.get("ExtractPath", ""),
                    "ServiceVersion": ds.get("ServiceVersion", service_version),
                }
                if entry["FileName"]:
                    entries.append(entry)
        return entries
    except Exception as e:
        return []


def inavi_build_download_url(entry: dict) -> str:
    vp = entry.get("VersionPath", "")
    fp = entry.get("FilePath", "")
    fn = entry.get("FileName", "")
    return f"{INAVI_CDN_BASE}/{vp}/{fp}/{fn}"


# ═══════════════════════════════════════════════════════════════
# Atlan API
# ═══════════════════════════════════════════════════════════════

def atlan_fetch_version(device_type: str):
    url = f"{ATLAN_CONF_URL}?ID={ATLAN_FIXED_ID}&TYPE={device_type}"
    try:
        resp = requests.get(url, timeout=10)
        resp.raise_for_status()
        text = resp.text
        main_m = re.search(r'main_ver=(\d+)', text)
        sub_m = re.search(r'sub_ver=(\d+)', text)
        if main_m and sub_m:
            return int(main_m.group(1)), int(sub_m.group(1))
    except Exception:
        pass
    return None, None


def atlan_fetch_modelinfo(device_type: str, main_ver: int, sub_ver: int) -> dict:
    url = f"http://setting.atlan.co.kr/release/navi/data/{main_ver}/modelinfo/{device_type}_INFO.txt"
    try:
        resp = requests.get(url, timeout=10)
        resp.raise_for_status()
        text = resp.text
        domain = ""
        packages = []
        lines = text.strip().split('\n')
        in_pkg = False
        for line in lines:
            line = line.strip()
            if line.startswith("DOMAIN="):
                domain = line.split("=", 1)[1]
            if re.match(r'^\d{8}_\d{8}$', line):
                in_pkg = True
                continue
            if in_pkg and '|' in line:
                parts = line.split('|')
                if len(parts) >= 4:
                    packages.append({
                        "name": parts[0],
                        "flags": parts[1],
                        "version": parts[2],
                        "dist_type": parts[3] if len(parts) > 3 else "",
                    })
        return {"domain": domain or "http://newatlan.ofscdn.com", "packages": packages}
    except Exception as e:
        return {"error": str(e)}


def atlan_build_download_urls(packages: list, main_ver: int, sub_ver: int,
                               domain: str = "http://newatlan.ofscdn.com",
                               override_main=None, override_sub=None) -> list:
    m = override_main or main_ver
    s = override_sub or sub_ver
    urls = []
    for pkg in packages:
        name = pkg["name"]
        url = f"{domain}/release/navi/data/{m}/{s}/{name}_{m}_{s}.zip"
        urls.append({"name": name, "url": url, "pkg": pkg})
    return urls


def atlan_is_legacy_device(device_type: str) -> bool:
    support = device_type.upper()
    if support == "ATLAN":
        return True
    if "CL" in support:
        return True
    return False


# ═══════════════════════════════════════════════════════════════
# Animated Canvas Widgets
# ═══════════════════════════════════════════════════════════════

class GlowProgressBar(ctk.CTkFrame):
    def __init__(self, master, color=COLORS["accent_blue"], height=8, **kw):
        super().__init__(master, height=height, fg_color=COLORS["progress_bg"],
                         corner_radius=4, **kw)
        self._color = color
        self._progress = 0.0
        self._target = 0.0
        self._glow_phase = 0.0
        self._bar = ctk.CTkFrame(self, height=height, fg_color=color,
                                  corner_radius=4)
        self._bar.place(relx=0, rely=0, relwidth=0.001, relheight=1)
        self._animating = False

    def set(self, value: float):
        self._target = max(0, min(1, value))
        if not self._animating:
            self._animating = True
            self._animate()

    def _animate(self):
        diff = self._target - self._progress
        if abs(diff) < 0.002:
            self._progress = self._target
            self._animating = False
        else:
            self._progress += diff * 0.15
            self.after(16, self._animate)
        w = max(0.001, self._progress)
        self._bar.place(relx=0, rely=0, relwidth=w, relheight=1)


class PulsingDot(ctk.CTkFrame):
    def __init__(self, master, color=COLORS["accent_green"], size=10, **kw):
        super().__init__(master, width=size, height=size, corner_radius=size//2,
                         fg_color=color, **kw)
        self._size = size
        self._color = color
        self._phase = 0.0
        self._running = False

    def start(self):
        self._running = True
        self._pulse()

    def stop(self):
        self._running = False
        self.configure(fg_color=self._color)

    def _pulse(self):
        if not self._running:
            return
        self._phase += 0.1
        alpha = int(128 + 127 * math.sin(self._phase))
        self.after(50, self._pulse)


class AnimatedCounter(ctk.CTkLabel):
    def __init__(self, master, **kw):
        super().__init__(master, **kw)
        self._current = 0.0
        self._target = 0.0
        self._animating = False

    def set_value(self, val: float, suffix: str = ""):
        self._target = val
        self._suffix = suffix
        if not self._animating:
            self._animating = True
            self._tick()

    def _tick(self):
        diff = self._target - self._current
        if abs(diff) < 0.5:
            self._current = self._target
            self._animating = False
        else:
            self._current += diff * 0.2
            self.after(16, self._tick)
        self.configure(text=f"{self._current:.1f}{self._suffix}")


# ═══════════════════════════════════════════════════════════════
# Custom Searchable Combobox
# ═══════════════════════════════════════════════════════════════

class SearchableCombobox(ctk.CTkFrame):
    def __init__(self, master, values=None, command=None, placeholder="검색...", **kw):
        super().__init__(master, fg_color="transparent", **kw)
        self._values = values or []
        self._filtered = list(self._values)
        self._command = command
        self._selected = ""
        self._dropdown_visible = False

        self._entry = ctk.CTkEntry(
            self, placeholder_text=placeholder,
            fg_color=COLORS["bg_input"], border_color=COLORS["border"],
            text_color=COLORS["text_primary"], corner_radius=10,
            height=40, font=ctk.CTkFont(size=13),
        )
        self._entry.pack(fill="x")
        self._entry.bind("<KeyRelease>", self._on_key)
        self._entry.bind("<FocusIn>", lambda e: self._show_dropdown())

        self._dropdown_frame = None

    def _on_key(self, event):
        query = self._entry.get().lower()
        self._filtered = [v for v in self._values if query in v.lower()]
        self._show_dropdown()

    def _show_dropdown(self):
        if self._dropdown_frame:
            self._dropdown_frame.destroy()
        if not self._filtered:
            return

        self._dropdown_frame = ctk.CTkScrollableFrame(
            self, fg_color=COLORS["bg_card"], corner_radius=10,
            height=min(200, len(self._filtered) * 32),
            border_width=1, border_color=COLORS["border"],
        )
        self._dropdown_frame.pack(fill="x", pady=(2, 0))

        for val in self._filtered[:50]:
            btn = ctk.CTkButton(
                self._dropdown_frame, text=val, anchor="w",
                fg_color="transparent", hover_color=COLORS["bg_card_hover"],
                text_color=COLORS["text_primary"], height=30,
                font=ctk.CTkFont(size=12),
                command=lambda v=val: self._select(v),
            )
            btn.pack(fill="x", padx=2, pady=1)

    def _select(self, value):
        self._selected = value
        self._entry.delete(0, "end")
        self._entry.insert(0, value)
        if self._dropdown_frame:
            self._dropdown_frame.destroy()
            self._dropdown_frame = None
        if self._command:
            self._command(value)

    def get(self):
        return self._selected or self._entry.get()

    def set(self, value):
        self._selected = value
        self._entry.delete(0, "end")
        self._entry.insert(0, value)

    def configure_values(self, values):
        self._values = values
        self._filtered = list(values)


# ═══════════════════════════════════════════════════════════════
# Glass Card Component
# ═══════════════════════════════════════════════════════════════

class GlassCard(ctk.CTkFrame):
    def __init__(self, master, title="", **kw):
        super().__init__(
            master, fg_color=COLORS["bg_card"], corner_radius=16,
            border_width=1, border_color=COLORS["glass_border"], **kw
        )
        if title:
            lbl = ctk.CTkLabel(
                self, text=title, font=ctk.CTkFont(size=15, weight="bold"),
                text_color=COLORS["text_primary"], anchor="w",
            )
            lbl.pack(fill="x", padx=20, pady=(16, 8))
            sep = ctk.CTkFrame(self, height=1, fg_color=COLORS["border"])
            sep.pack(fill="x", padx=20)


# ═══════════════════════════════════════════════════════════════
# iNavi Tab
# ═══════════════════════════════════════════════════════════════

class INaviTab(ctk.CTkFrame):
    def __init__(self, master, app):
        super().__init__(master, fg_color="transparent")
        self.app = app
        self._versions = []
        self._download_entries = []
        self._abort = False
        self._build_ui()

    def _build_ui(self):
        header = ctk.CTkLabel(
            self, text="🛰  iNavi 다운로더",
            font=ctk.CTkFont(size=22, weight="bold"),
            text_color=COLORS["accent_blue"],
        )
        header.pack(pady=(10, 5))
        sub = ctk.CTkLabel(
            self, text="아이나비 내비게이션 맵 다운로드",
            font=ctk.CTkFont(size=12),
            text_color=COLORS["text_secondary"],
        )
        sub.pack(pady=(0, 15))

        card = GlassCard(self, title="기기 선택")
        card.pack(fill="x", padx=20, pady=5)
        all_models = INAVI_MODELS + INAVI_3RD_PARTY
        self.model_combo = SearchableCombobox(
            card, values=sorted(all_models),
            command=self._on_model_select,
            placeholder="모델명 검색 (예: INAVI_X1)",
        )
        self.model_combo.pack(fill="x", padx=20, pady=(10, 5))

        self.model_info = ctk.CTkLabel(
            card, text="", font=ctk.CTkFont(size=11),
            text_color=COLORS["text_secondary"],
        )
        self.model_info.pack(fill="x", padx=20, pady=(0, 15))

        ver_card = GlassCard(self, title="버전 선택")
        ver_card.pack(fill="x", padx=20, pady=5)
        self.ver_combo = ctk.CTkComboBox(
            ver_card, values=["기기를 먼저 선택하세요"],
            fg_color=COLORS["bg_input"], border_color=COLORS["border"],
            button_color=COLORS["accent_blue"],
            dropdown_fg_color=COLORS["bg_card"],
            text_color=COLORS["text_primary"],
            font=ctk.CTkFont(size=13), height=40, corner_radius=10,
            state="disabled",
        )
        self.ver_combo.pack(fill="x", padx=20, pady=(10, 15))

        path_card = GlassCard(self, title="설치 경로")
        path_card.pack(fill="x", padx=20, pady=5)
        path_row = ctk.CTkFrame(path_card, fg_color="transparent")
        path_row.pack(fill="x", padx=20, pady=(10, 15))
        self.path_entry = ctk.CTkEntry(
            path_row, placeholder_text="다운로드 경로를 선택하세요",
            fg_color=COLORS["bg_input"], border_color=COLORS["border"],
            text_color=COLORS["text_primary"], corner_radius=10,
            height=40, font=ctk.CTkFont(size=13),
        )
        self.path_entry.pack(side="left", fill="x", expand=True, padx=(0, 8))
        browse_btn = ctk.CTkButton(
            path_row, text="📁", width=45, height=40,
            fg_color=COLORS["accent_purple"], hover_color=COLORS["accent_blue"],
            corner_radius=10, font=ctk.CTkFont(size=16),
            command=self._browse,
        )
        browse_btn.pack(side="right")

        prog_card = GlassCard(self, title="다운로드 진행")
        prog_card.pack(fill="x", padx=20, pady=5)
        self.progress_bar = GlowProgressBar(prog_card, color=COLORS["accent_blue"])
        self.progress_bar.pack(fill="x", padx=20, pady=(10, 5))
        self.progress_label = ctk.CTkLabel(
            prog_card, text="대기 중", font=ctk.CTkFont(size=12),
            text_color=COLORS["text_secondary"],
        )
        self.progress_label.pack(fill="x", padx=20, pady=(0, 5))
        self.status_label = ctk.CTkLabel(
            prog_card, text="", font=ctk.CTkFont(size=11),
            text_color=COLORS["text_dim"],
        )
        self.status_label.pack(fill="x", padx=20, pady=(0, 15))

        btn_row = ctk.CTkFrame(self, fg_color="transparent")
        btn_row.pack(fill="x", padx=20, pady=10)
        self.start_btn = ctk.CTkButton(
            btn_row, text="⬇  다운로드 시작", height=48,
            fg_color=COLORS["accent_blue"], hover_color=COLORS["accent_blue_hover"],
            corner_radius=12, font=ctk.CTkFont(size=15, weight="bold"),
            command=self._start_download,
        )
        self.start_btn.pack(side="left", fill="x", expand=True, padx=(0, 5))
        self.stop_btn = ctk.CTkButton(
            btn_row, text="⏹ 중지", height=48, width=100,
            fg_color=COLORS["accent_red"], hover_color="#ff7777",
            corner_radius=12, font=ctk.CTkFont(size=14),
            command=self._stop_download, state="disabled",
        )
        self.stop_btn.pack(side="right")

    def _browse(self):
        from tkinter import filedialog
        path = filedialog.askdirectory()
        if path:
            self.path_entry.delete(0, "end")
            self.path_entry.insert(0, path)

    def _on_model_select(self, model):
        self.model_info.configure(text=f"조회 중...")
        self.ver_combo.configure(state="disabled")
        threading.Thread(target=self._fetch_versions_bg, args=(model,), daemon=True).start()

    def _fetch_versions_bg(self, model):
        versions = inavi_fetch_versions(model)
        self._versions = versions
        self.after(0, lambda: self._update_versions(versions))

    def _update_versions(self, versions):
        if versions and "error" in versions[0]:
            self.model_info.configure(text=f"조회 실패: {versions[0]['error']}")
            return
        if not versions:
            self.model_info.configure(text="버전 정보 없음")
            return
        ver_strs = [f"v{v['ServiceVersion']} (Mem:{v['Memory']})" for v in versions]
        self.ver_combo.configure(values=ver_strs, state="normal")
        self.ver_combo.set(ver_strs[0])
        self.model_info.configure(text=f"{len(versions)}개 버전 확인됨")

    def _start_download(self):
        model = self.model_combo.get()
        dest = self.path_entry.get()
        if not model or not dest:
            self.status_label.configure(text="모델과 경로를 먼저 선택하세요",
                                         text_color=COLORS["accent_red"])
            return
        if not self._versions:
            self.status_label.configure(text="버전 정보를 먼저 조회하세요",
                                         text_color=COLORS["accent_red"])
            return

        idx = 0
        try:
            sel = self.ver_combo.get()
            for i, v in enumerate(self._versions):
                if f"v{v['ServiceVersion']}" in sel:
                    idx = i
                    break
        except Exception:
            pass

        ver = self._versions[idx]
        self._abort = False
        self.start_btn.configure(state="disabled")
        self.stop_btn.configure(state="normal")
        threading.Thread(
            target=self._download_bg,
            args=(model, ver, dest),
            daemon=True,
        ).start()

    def _download_bg(self, model, ver, dest):
        sv = ver["ServiceVersion"]
        mem = ver.get("Memory", "8192")
        self.after(0, lambda: self.progress_label.configure(text=f"XML 목록 조회 중..."))
        entries = inavi_fetch_xml_list(model, sv, mem)
        if not entries:
            self.after(0, lambda: self.status_label.configure(
                text="다운로드 목록을 가져올 수 없습니다",
                text_color=COLORS["accent_red"]))
            self.after(0, lambda: self.start_btn.configure(state="normal"))
            self.after(0, lambda: self.stop_btn.configure(state="disabled"))
            return

        total = len(entries)
        done = 0
        failed = 0
        max_concurrent = self.app.max_concurrent

        def download_one(entry):
            nonlocal done, failed
            if self._abort:
                return
            url = inavi_build_download_url(entry)
            fn = entry["FileName"]
            extract_path = entry.get("ExtractPath", "")
            target_dir = os.path.join(dest, extract_path) if extract_path else dest
            os.makedirs(target_dir, exist_ok=True)
            zip_path = os.path.join(target_dir, fn)
            try:
                resp = requests.get(url, stream=True, timeout=60)
                resp.raise_for_status()
                with open(zip_path, 'wb') as f:
                    for chunk in resp.iter_content(8192):
                        if self._abort:
                            return
                        f.write(chunk)
                if fn.endswith('.zip'):
                    try:
                        with zipfile.ZipFile(zip_path) as zf:
                            zf.extractall(target_dir)
                        os.remove(zip_path)
                    except Exception:
                        pass
                done += 1
            except Exception:
                failed += 1
            pct = (done + failed) / total
            self.after(0, lambda: self._update_progress(pct, done, failed, total))

        with ThreadPoolExecutor(max_workers=max_concurrent) as pool:
            futures = [pool.submit(download_one, e) for e in entries]
            for f in as_completed(futures):
                pass

        self.after(0, lambda: self._download_complete(done, failed, total))

    def _update_progress(self, pct, done, failed, total):
        self.progress_bar.set(pct)
        self.progress_label.configure(text=f"다운로드: {done}/{total} 완료, {failed} 실패")

    def _download_complete(self, done, failed, total):
        self.start_btn.configure(state="normal")
        self.stop_btn.configure(state="disabled")
        self.progress_bar.set(1.0)
        self.status_label.configure(
            text=f"완료! 설치 {done}개 / 실패 {failed}개 (총 {total}개)",
            text_color=COLORS["accent_green"])

    def _stop_download(self):
        self._abort = True
        self.status_label.configure(text="중지 요청됨...", text_color=COLORS["accent_orange"])


# ═══════════════════════════════════════════════════════════════
# Atlan Tab
# ═══════════════════════════════════════════════════════════════

class AtlanTab(ctk.CTkFrame):
    def __init__(self, master, app):
        super().__init__(master, fg_color="transparent")
        self.app = app
        self._main_ver = None
        self._sub_ver = None
        self._latest_main = None
        self._latest_sub = None
        self._packages = []
        self._domain = ""
        self._abort = False
        self._build_ui()

    def _build_ui(self):
        header = ctk.CTkLabel(
            self, text="🗺  아틀란 다운로더",
            font=ctk.CTkFont(size=22, weight="bold"),
            text_color=COLORS["accent_purple"],
        )
        header.pack(pady=(10, 5))
        sub = ctk.CTkLabel(
            self, text="아틀란 내비게이션 맵 다운로드 & 설치",
            font=ctk.CTkFont(size=12),
            text_color=COLORS["text_secondary"],
        )
        sub.pack(pady=(0, 15))

        card = GlassCard(self, title="기기 선택")
        card.pack(fill="x", padx=20, pady=5)
        self.model_combo = SearchableCombobox(
            card, values=sorted(ATLAN_DEVICES),
            command=self._on_model_select,
            placeholder="아틀란 기기명 검색",
        )
        self.model_combo.pack(fill="x", padx=20, pady=(10, 5))

        self.ver_info = ctk.CTkLabel(
            card, text="", font=ctk.CTkFont(size=11),
            text_color=COLORS["text_secondary"],
        )
        self.ver_info.pack(fill="x", padx=20, pady=(0, 15))

        mode_card = GlassCard(self, title="업데이트 모드")
        mode_card.pack(fill="x", padx=20, pady=5)
        mode_row = ctk.CTkFrame(mode_card, fg_color="transparent")
        mode_row.pack(fill="x", padx=20, pady=(10, 15))
        self.mode_var = ctk.StringVar(value="latest")
        self.final_btn = ctk.CTkRadioButton(
            mode_row, text="최종버전 (기기 현재 버전)",
            variable=self.mode_var, value="final",
            fg_color=COLORS["accent_blue"], border_color=COLORS["border"],
            text_color=COLORS["text_primary"],
            font=ctk.CTkFont(size=13),
        )
        self.final_btn.pack(anchor="w", pady=2)
        self.latest_btn = ctk.CTkRadioButton(
            mode_row, text="최신버전 (최신 지도)",
            variable=self.mode_var, value="latest",
            fg_color=COLORS["accent_green"], border_color=COLORS["border"],
            text_color=COLORS["text_primary"],
            font=ctk.CTkFont(size=13),
        )
        self.latest_btn.pack(anchor="w", pady=2)

        path_card = GlassCard(self, title="설치 경로")
        path_card.pack(fill="x", padx=20, pady=5)
        path_row = ctk.CTkFrame(path_card, fg_color="transparent")
        path_row.pack(fill="x", padx=20, pady=(10, 15))
        self.path_entry = ctk.CTkEntry(
            path_row, placeholder_text="다운로드 경로 선택",
            fg_color=COLORS["bg_input"], border_color=COLORS["border"],
            text_color=COLORS["text_primary"], corner_radius=10,
            height=40, font=ctk.CTkFont(size=13),
        )
        self.path_entry.pack(side="left", fill="x", expand=True, padx=(0, 8))
        browse_btn = ctk.CTkButton(
            path_row, text="📁", width=45, height=40,
            fg_color=COLORS["accent_purple"], hover_color=COLORS["accent_blue"],
            corner_radius=10, font=ctk.CTkFont(size=16),
            command=self._browse,
        )
        browse_btn.pack(side="right")

        prog_card = GlassCard(self, title="다운로드 진행")
        prog_card.pack(fill="x", padx=20, pady=5)
        self.dl_bar = GlowProgressBar(prog_card, color=COLORS["accent_blue"])
        self.dl_bar.pack(fill="x", padx=20, pady=(10, 3))
        self.dl_label = ctk.CTkLabel(
            prog_card, text="다운로드: 대기",
            font=ctk.CTkFont(size=11), text_color=COLORS["text_secondary"],
        )
        self.dl_label.pack(fill="x", padx=20)
        self.inst_bar = GlowProgressBar(prog_card, color=COLORS["accent_green"])
        self.inst_bar.pack(fill="x", padx=20, pady=(5, 3))
        self.inst_label = ctk.CTkLabel(
            prog_card, text="설치: 대기",
            font=ctk.CTkFont(size=11), text_color=COLORS["text_secondary"],
        )
        self.inst_label.pack(fill="x", padx=20, pady=(0, 15))

        btn_row = ctk.CTkFrame(self, fg_color="transparent")
        btn_row.pack(fill="x", padx=20, pady=10)
        self.start_btn = ctk.CTkButton(
            btn_row, text="⬇  업데이트 시작", height=48,
            fg_color=COLORS["accent_purple"], hover_color=COLORS["accent_blue"],
            corner_radius=12, font=ctk.CTkFont(size=15, weight="bold"),
            command=self._start_download,
        )
        self.start_btn.pack(side="left", fill="x", expand=True, padx=(0, 5))
        self.stop_btn = ctk.CTkButton(
            btn_row, text="⏹ 중지", height=48, width=100,
            fg_color=COLORS["accent_red"], hover_color="#ff7777",
            corner_radius=12, font=ctk.CTkFont(size=14),
            command=self._stop_download, state="disabled",
        )
        self.stop_btn.pack(side="right")

    def _browse(self):
        from tkinter import filedialog
        path = filedialog.askdirectory()
        if path:
            self.path_entry.delete(0, "end")
            self.path_entry.insert(0, path)

    def _on_model_select(self, model):
        self.ver_info.configure(text="버전 조회 중...")
        threading.Thread(target=self._fetch_ver_bg, args=(model,), daemon=True).start()

    def _fetch_ver_bg(self, model):
        main_v, sub_v = atlan_fetch_version(model)
        self._main_ver = main_v
        self._sub_ver = sub_v

        lat_main, lat_sub = atlan_fetch_version(ATLAN_LATEST_REF)
        self._latest_main = lat_main
        self._latest_sub = lat_sub

        is_legacy = atlan_is_legacy_device(model)

        def update():
            if main_v is None:
                self.ver_info.configure(text="버전 조회 실패")
                return
            txt = f"최종버전: {main_v}.{sub_v}"
            if lat_main:
                txt += f"  |  최신버전: {lat_main}.{lat_sub}"
            if is_legacy:
                txt += "  ⚠ 최신맵 미지원"
                self.latest_btn.configure(state="disabled")
            else:
                self.latest_btn.configure(state="normal")
            self.ver_info.configure(text=txt)
        self.after(0, update)

    def _start_download(self):
        model = self.model_combo.get()
        dest = self.path_entry.get()
        if not model or not dest:
            self.dl_label.configure(text="모델과 경로를 선택하세요",
                                     text_color=COLORS["accent_red"])
            return
        if self._main_ver is None:
            self.dl_label.configure(text="버전 정보를 먼저 조회하세요",
                                     text_color=COLORS["accent_red"])
            return

        self._abort = False
        self.start_btn.configure(state="disabled")
        self.stop_btn.configure(state="normal")
        threading.Thread(target=self._download_bg, args=(model, dest), daemon=True).start()

    def _download_bg(self, model, dest):
        mode = self.mode_var.get()
        m, s = self._main_ver, self._sub_ver

        self.after(0, lambda: self.dl_label.configure(text="패키지 목록 조회 중..."))
        info = atlan_fetch_modelinfo(model, m, s)
        if "error" in info:
            self.after(0, lambda: self.dl_label.configure(
                text=f"조회 실패: {info['error']}", text_color=COLORS["accent_red"]))
            self.after(0, lambda: self.start_btn.configure(state="normal"))
            self.after(0, lambda: self.stop_btn.configure(state="disabled"))
            return

        packages = info["packages"]
        domain = info["domain"]
        override_m = self._latest_main if mode == "latest" else None
        override_s = self._latest_sub if mode == "latest" else None
        urls = atlan_build_download_urls(packages, m, s, domain, override_m, override_s)

        total = len(urls)
        done = 0
        failed = 0
        extracted = 0
        max_concurrent = self.app.max_concurrent
        dest_dir = os.path.join(dest, sanitize_folder_name(model))
        os.makedirs(dest_dir, exist_ok=True)

        def download_one(item):
            nonlocal done, failed, extracted
            if self._abort:
                return
            url = item["url"]
            name = item["name"]
            zip_path = os.path.join(dest_dir, f"{name}.zip")
            try:
                resp = requests.get(url, stream=True, timeout=120)
                resp.raise_for_status()
                with open(zip_path, 'wb') as f:
                    for chunk in resp.iter_content(8192):
                        if self._abort:
                            return
                        f.write(chunk)
                done += 1
                self.after(0, lambda: self._update_dl(done, failed, total))
                try:
                    with zipfile.ZipFile(zip_path) as zf:
                        zf.extractall(dest_dir)
                    os.remove(zip_path)
                    extracted += 1
                except Exception:
                    pass
                self.after(0, lambda: self._update_inst(extracted, total))
            except Exception:
                failed += 1
                self.after(0, lambda: self._update_dl(done, failed, total))

        with ThreadPoolExecutor(max_workers=max_concurrent) as pool:
            futures = [pool.submit(download_one, item) for item in urls]
            for f in as_completed(futures):
                pass

        self.after(0, lambda: self._complete(done, failed, extracted, total))

    def _update_dl(self, done, failed, total):
        pct = (done + failed) / max(total, 1)
        self.dl_bar.set(pct)
        self.dl_label.configure(text=f"다운로드: {done}/{total} (실패 {failed})")

    def _update_inst(self, extracted, total):
        pct = extracted / max(total, 1)
        self.inst_bar.set(pct)
        self.inst_label.configure(text=f"설치: {extracted}/{total}")

    def _complete(self, done, failed, extracted, total):
        self.start_btn.configure(state="normal")
        self.stop_btn.configure(state="disabled")
        self.dl_bar.set(1.0)
        self.inst_bar.set(1.0)
        self.dl_label.configure(
            text=f"완료! 다운로드 {done}개 / 실패 {failed}개 (총 {total}개)",
            text_color=COLORS["accent_green"])
        self.inst_label.configure(
            text=f"설치 완료: {extracted}개",
            text_color=COLORS["accent_green"])

    def _stop_download(self):
        self._abort = True
        self.dl_label.configure(text="중지 요청됨...", text_color=COLORS["accent_orange"])


# ═══════════════════════════════════════════════════════════════
# Settings Tab
# ═══════════════════════════════════════════════════════════════

class SettingsTab(ctk.CTkFrame):
    def __init__(self, master, app):
        super().__init__(master, fg_color="transparent")
        self.app = app
        self._build_ui()

    def _build_ui(self):
        header = ctk.CTkLabel(
            self, text="⚙  설정",
            font=ctk.CTkFont(size=22, weight="bold"),
            text_color=COLORS["text_primary"],
        )
        header.pack(pady=(10, 15))

        card1 = GlassCard(self, title="다운로드 설정")
        card1.pack(fill="x", padx=20, pady=5)
        row = ctk.CTkFrame(card1, fg_color="transparent")
        row.pack(fill="x", padx=20, pady=(10, 15))
        ctk.CTkLabel(
            row, text="동시 다운로드 수:", font=ctk.CTkFont(size=13),
            text_color=COLORS["text_primary"],
        ).pack(side="left")
        self.concurrent_slider = ctk.CTkSlider(
            row, from_=1, to=64, number_of_steps=63,
            fg_color=COLORS["progress_bg"], progress_color=COLORS["accent_blue"],
            button_color=COLORS["accent_blue"],
            button_hover_color=COLORS["accent_blue_hover"],
            command=self._on_concurrent_change,
        )
        self.concurrent_slider.set(self.app.max_concurrent)
        self.concurrent_slider.pack(side="left", fill="x", expand=True, padx=10)
        self.concurrent_label = ctk.CTkLabel(
            row, text=str(self.app.max_concurrent),
            font=ctk.CTkFont(size=14, weight="bold"),
            text_color=COLORS["accent_blue"], width=30,
        )
        self.concurrent_label.pack(side="right")

        card2 = GlassCard(self, title="테마")
        card2.pack(fill="x", padx=20, pady=5)
        self.theme_switch = ctk.CTkSwitch(
            card2, text="다크 모드", font=ctk.CTkFont(size=13),
            text_color=COLORS["text_primary"],
            fg_color=COLORS["progress_bg"],
            progress_color=COLORS["accent_blue"],
            button_color=COLORS["accent_blue"],
        )
        self.theme_switch.select()
        self.theme_switch.pack(padx=20, pady=(10, 15), anchor="w")

        card3 = GlassCard(self, title="정보")
        card3.pack(fill="x", padx=20, pady=5)
        info_text = (
            "Navi Downloader v2.0\n"
            "아이나비 & 아틀란 통합 다운로더\n\n"
            "지원 기기:\n"
            f"  아이나비: {len(INAVI_MODELS) + len(INAVI_3RD_PARTY)}종\n"
            f"  아틀란: {len(ATLAN_DEVICES)}종+"
        )
        ctk.CTkLabel(
            card3, text=info_text, font=ctk.CTkFont(size=12),
            text_color=COLORS["text_secondary"], justify="left",
        ).pack(padx=20, pady=(10, 15), anchor="w")

    def _on_concurrent_change(self, val):
        v = int(val)
        self.app.max_concurrent = v
        self.concurrent_label.configure(text=str(v))


# ═══════════════════════════════════════════════════════════════
# Main Application
# ═══════════════════════════════════════════════════════════════

class NaviDownloaderApp(ctk.CTk):
    def __init__(self):
        super().__init__()
        self.title("Navi Downloader - 통합 내비게이션 다운로더")
        self.geometry("680x900")
        self.minsize(600, 700)
        self.max_concurrent = 4

        ctk.set_appearance_mode("dark")
        ctk.set_default_color_theme("blue")

        self.configure(fg_color=COLORS["bg_dark"])

        self._build_ui()
        self._show_tab("inavi")

    def _build_ui(self):
        title_bar = ctk.CTkFrame(self, fg_color=COLORS["bg_card"], height=60, corner_radius=0)
        title_bar.pack(fill="x")
        title_bar.pack_propagate(False)

        logo_label = ctk.CTkLabel(
            title_bar, text="🧭  Navi Downloader",
            font=ctk.CTkFont(size=18, weight="bold"),
            text_color=COLORS["text_primary"],
        )
        logo_label.pack(side="left", padx=20)

        ver_label = ctk.CTkLabel(
            title_bar, text="v2.0",
            font=ctk.CTkFont(size=11),
            text_color=COLORS["text_dim"],
        )
        ver_label.pack(side="right", padx=20)

        nav_bar = ctk.CTkFrame(self, fg_color=COLORS["bg_card"], height=50, corner_radius=0)
        nav_bar.pack(fill="x", pady=(0, 1))
        nav_bar.pack_propagate(False)

        self._tab_buttons = {}
        tabs = [
            ("inavi", "🛰 아이나비", COLORS["accent_blue"]),
            ("atlan", "🗺 아틀란", COLORS["accent_purple"]),
            ("settings", "⚙ 설정", COLORS["text_secondary"]),
        ]
        for tab_id, label, color in tabs:
            btn = ctk.CTkButton(
                nav_bar, text=label, height=40,
                fg_color="transparent",
                hover_color=COLORS["bg_card_hover"],
                text_color=COLORS["text_secondary"],
                font=ctk.CTkFont(size=14),
                corner_radius=8,
                command=lambda t=tab_id: self._show_tab(t),
            )
            btn.pack(side="left", fill="y", padx=3, pady=5)
            self._tab_buttons[tab_id] = (btn, color)

        self._tab_indicator = ctk.CTkFrame(
            self, height=3, fg_color=COLORS["accent_blue"], corner_radius=2
        )
        self._tab_indicator.pack(fill="x", padx=20)

        self._content = ctk.CTkFrame(self, fg_color="transparent")
        self._content.pack(fill="both", expand=True)

        self._tabs = {}
        scroll_inavi = ctk.CTkScrollableFrame(self._content, fg_color="transparent")
        self._tabs["inavi"] = scroll_inavi
        self._tabs["inavi_widget"] = INaviTab(scroll_inavi, self)
        self._tabs["inavi_widget"].pack(fill="both", expand=True)

        scroll_atlan = ctk.CTkScrollableFrame(self._content, fg_color="transparent")
        self._tabs["atlan"] = scroll_atlan
        self._tabs["atlan_widget"] = AtlanTab(scroll_atlan, self)
        self._tabs["atlan_widget"].pack(fill="both", expand=True)

        self._tabs["settings"] = SettingsTab(self._content, self)

        self._current_tab = None

    def _show_tab(self, tab_id):
        if self._current_tab == tab_id:
            return

        for tid, (btn, _) in self._tab_buttons.items():
            if tid == tab_id:
                btn.configure(
                    fg_color=self._tab_buttons[tid][1],
                    text_color="#ffffff",
                    font=ctk.CTkFont(size=14, weight="bold"),
                )
            else:
                btn.configure(
                    fg_color="transparent",
                    text_color=COLORS["text_secondary"],
                    font=ctk.CTkFont(size=14),
                )

        _, color = self._tab_buttons[tab_id]
        self._tab_indicator.configure(fg_color=color)

        for key in ["inavi", "atlan", "settings"]:
            widget = self._tabs[key]
            widget.pack_forget()

        target = self._tabs[tab_id]
        target.pack(in_=self._content, fill="both", expand=True)
        self._current_tab = tab_id


# ═══════════════════════════════════════════════════════════════
# Entry Point
# ═══════════════════════════════════════════════════════════════

if __name__ == "__main__":
    app = NaviDownloaderApp()
    app.mainloop()
