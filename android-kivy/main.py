"""
Navi Downloader - Android (Kivy/KivyMD)
아이나비 & 아틀란 통합 내비게이션 맵 다운로더
"""

import os
import re
import io
import threading
import zipfile
import json
from concurrent.futures import ThreadPoolExecutor, as_completed

import requests

from kivy.lang import Builder
from kivy.clock import Clock
from kivy.metrics import dp
from kivy.properties import StringProperty, NumericProperty, BooleanProperty, ListProperty
from kivy.animation import Animation
from kivy.utils import get_color_from_hex

from kivymd.app import MDApp
from kivymd.uix.screen import MDScreen
from kivymd.uix.screenmanager import MDScreenManager
from kivymd.uix.card import MDCard
from kivymd.uix.label import MDLabel
from kivymd.uix.button import MDButton, MDButtonText, MDIconButton, MDFabButton
from kivymd.uix.textfield import MDTextField
from kivymd.uix.progressindicator import MDLinearProgressIndicator
from kivymd.uix.list import MDList, MDListItem, MDListItemLeadingIcon, MDListItemHeadingText, MDListItemSupportingText
from kivymd.uix.navigationbar import MDNavigationBar, MDNavigationItem, MDNavigationItemIcon, MDNavigationItemLabel
from kivymd.uix.dialog import MDDialog, MDDialogHeadlineText, MDDialogContentContainer, MDDialogButtonContainer, MDDialogSupportingText
from kivymd.uix.snackbar import MDSnackbar, MDSnackbarText
from kivymd.uix.menu import MDDropdownMenu
from kivymd.uix.selectioncontrol import MDSwitch
from kivymd.uix.slider import MDSlider, MDSliderHandle
from kivymd.uix.boxlayout import MDBoxLayout
from kivymd.uix.scrollview import MDScrollView
from kivymd.uix.divider import MDDivider
from kivymd.uix.chip import MDChip, MDChipText
import xml.etree.ElementTree as ET

# ═══════════════════════════════════════════════════════════════
# API Constants (same as desktop)
# ═══════════════════════════════════════════════════════════════

INAVI_VERLIST_URL = "http://www.inavi.com/_Menu/iNaviManager/Note/GetVerList.asp"
INAVI_ARCAS_URL = "http://www.inavi.com/_Menu/iNaviManager/_Arcas"
INAVI_CDN_BASE = "http://dn.cdn1.inavi.com/_IDNS_Data"
INAVI_POST_PARAMS = {
    "Type": "4369EA1CF15BEEAA0402F7",
    "UserID": "",
    "AgentFlag": "9B2BC0AFBE873F817F7531FD9658C7D993ACBC91F5A1",
    "MemberCode": "8A6BCE9DB508F0A6EE6374",
    "AppVersion": "",
    "AppBuildVersion": "",
}

ATLAN_CONF_URL = "http://aumapp.atlan.co.kr/aum_ver01/adt_conf.asp"
ATLAN_FIXED_ID = "ATLAN_DL"
ATLAN_LATEST_REF = "Finedrive-Q100BLACK"

INAVI_MODELS = [
    "INAVI_M1", "INAVI_GX", "INAVI_ES300", "INAVI_TZ", "INAVI_AE",
    "INAVI_AL", "INAVI_AP", "INAVI_X1", "INAVI_X3", "INAVI_M100",
    "INAVI_M300", "INAVI_M500", "INAVI_M800", "INAVI_M1000", "INAVI_M3000",
    "INAVI_V9", "INAVI_V10", "INAVI_LS300T", "INAVI_LS500T", "INAVI_LS700",
    "INAVI_LS800T", "INAVI_LS900", "INAVI_LS1000T", "INAVI_KP700",
    "INAVI_KP800", "INAVI_KP900", "INAVI_K11", "INAVI_R11",
    "INAVI_CUBE", "INAVI_X1CUBE", "INAVI_X3CUBE", "INAVI_EX", "INAVI_UX",
    "INAVI_NP500", "INAVI_NP500D", "INAVI_RS", "INAVI_RSPLUS",
    "INAVI_STK", "INAVI_A8000", "INAVI_I5",
]

ATLAN_DEVICES = [
    "Finedrive-Q100BLACK", "Finedrive-Q100", "Finedrive-Q90",
    "Finedrive-Q80", "Finedrive-Q70", "Finedrive-Q60",
    "Finedrive-Q50", "Finedrive-Q500", "Finedrive-Q400",
    "Finedrive-Q300", "Finedrive-Q200", "Finedrive-LQ500",
    "Finedrive-LQ400", "Finedrive-LQ300",
]

# ═══════════════════════════════════════════════════════════════
# API Functions
# ═══════════════════════════════════════════════════════════════

def inavi_fetch_versions(model_code):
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
                versions.append({"ServiceVersion": sv, "Memory": mem})
        return sorted(versions, key=lambda v: v["ServiceVersion"], reverse=True)
    except Exception as e:
        return [{"error": str(e)}]


def inavi_fetch_xml_list(model_code, service_version, memory="8192"):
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
                }
                if entry["FileName"]:
                    entries.append(entry)
        return entries
    except Exception:
        return []


def atlan_fetch_version(device_type):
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


def atlan_fetch_modelinfo(device_type, main_ver, sub_ver):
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
                if len(parts) >= 3:
                    packages.append({"name": parts[0], "version": parts[2]})
        return {"domain": domain or "http://newatlan.ofscdn.com", "packages": packages}
    except Exception as e:
        return {"error": str(e)}


# ═══════════════════════════════════════════════════════════════
# KV Layout
# ═══════════════════════════════════════════════════════════════

KV = '''
#:import get_color_from_hex kivy.utils.get_color_from_hex
#:import dp kivy.metrics.dp
#:import Animation kivy.animation.Animation

<NaviCard>:
    style: "elevated"
    md_bg_color: get_color_from_hex("#1a1a2e")
    radius: [dp(16)]
    padding: [dp(16)]
    size_hint_y: None
    height: self.minimum_height
    elevation: 2

<GradientHeader@MDBoxLayout>:
    md_bg_color: get_color_from_hex("#1a1a3e")
    size_hint_y: None
    height: dp(80)
    padding: [dp(20), dp(10)]

MDScreen:
    md_bg_color: get_color_from_hex("#0f0f1a")

    MDBoxLayout:
        orientation: "vertical"

        # Header
        MDBoxLayout:
            md_bg_color: get_color_from_hex("#1a1a2e")
            size_hint_y: None
            height: dp(64)
            padding: [dp(16), dp(8)]

            MDLabel:
                text: "Navi Downloader"
                font_style: "Title"
                role: "large"
                theme_text_color: "Custom"
                text_color: get_color_from_hex("#e8e8f0")

            MDLabel:
                text: "v2.0"
                font_style: "Label"
                role: "small"
                theme_text_color: "Custom"
                text_color: get_color_from_hex("#555570")
                halign: "right"

        # Content area
        MDScreenManager:
            id: screen_manager

            MDScreen:
                name: "inavi"
                MDScrollView:
                    MDBoxLayout:
                        id: inavi_content
                        orientation: "vertical"
                        padding: [dp(16), dp(12)]
                        spacing: dp(12)
                        adaptive_height: True

            MDScreen:
                name: "atlan"
                MDScrollView:
                    MDBoxLayout:
                        id: atlan_content
                        orientation: "vertical"
                        padding: [dp(16), dp(12)]
                        spacing: dp(12)
                        adaptive_height: True

            MDScreen:
                name: "settings"
                MDScrollView:
                    MDBoxLayout:
                        id: settings_content
                        orientation: "vertical"
                        padding: [dp(16), dp(12)]
                        spacing: dp(12)
                        adaptive_height: True

        # Bottom Navigation
        MDNavigationBar:
            md_bg_color: get_color_from_hex("#1a1a2e")
            on_switch_tabs: app.on_tab_switch(*args)

            MDNavigationItem:
                MDNavigationItemIcon:
                    icon: "satellite-variant"
                MDNavigationItemLabel:
                    text: "아이나비"

            MDNavigationItem:
                MDNavigationItemIcon:
                    icon: "map-marker-radius"
                MDNavigationItemLabel:
                    text: "아틀란"

            MDNavigationItem:
                MDNavigationItemIcon:
                    icon: "cog"
                MDNavigationItemLabel:
                    text: "설정"

<NaviCard@MDCard>:
    style: "elevated"
    md_bg_color: get_color_from_hex("#1a1a2e")
    radius: [dp(16)]
    padding: [dp(16)]
    size_hint_y: None
    height: self.minimum_height
    elevation: 2
'''

# ═══════════════════════════════════════════════════════════════
# Main App
# ═══════════════════════════════════════════════════════════════

class NaviDownloaderApp(MDApp):
    inavi_progress = NumericProperty(0)
    atlan_progress = NumericProperty(0)
    inavi_status = StringProperty("대기 중")
    atlan_status = StringProperty("대기 중")

    def __init__(self, **kwargs):
        super().__init__(**kwargs)
        self.theme_cls.theme_style = "Dark"
        self.theme_cls.primary_palette = "Blue"
        self.max_concurrent = 4
        self._inavi_versions = []
        self._inavi_model = ""
        self._atlan_main = None
        self._atlan_sub = None
        self._atlan_latest_main = None
        self._atlan_latest_sub = None
        self._abort = False

    def build(self):
        return Builder.load_string(KV)

    def on_start(self):
        self._build_inavi_tab()
        self._build_atlan_tab()
        self._build_settings_tab()

    def on_tab_switch(self, bar, item, item_icon, item_text):
        tabs = {"아이나비": "inavi", "아틀란": "atlan", "설정": "settings"}
        screen = tabs.get(item_text, "inavi")
        self.root.ids.screen_manager.current = screen

    # ─── iNavi Tab ────────────────────────────────────────
    def _build_inavi_tab(self):
        content = self.root.ids.inavi_content

        # Title
        title = MDLabel(
            text="[b]🛰  iNavi 다운로더[/b]",
            markup=True,
            font_style="Headline",
            role="small",
            theme_text_color="Custom",
            text_color=get_color_from_hex("#4f7cff"),
            halign="center",
            adaptive_height=True,
        )
        content.add_widget(title)

        subtitle = MDLabel(
            text="아이나비 내비게이션 맵 다운로드",
            font_style="Body",
            role="medium",
            theme_text_color="Custom",
            text_color=get_color_from_hex("#8888a8"),
            halign="center",
            adaptive_height=True,
        )
        content.add_widget(subtitle)

        # Model selection card
        model_card = MDCard(
            style="elevated",
            md_bg_color=get_color_from_hex("#1a1a2e"),
            radius=[dp(16)],
            padding=[dp(16)],
            size_hint_y=None,
            orientation="vertical",
            spacing=dp(8),
        )
        model_card.height = dp(130)

        model_card.add_widget(MDLabel(
            text="[b]기기 선택[/b]", markup=True,
            font_style="Title", role="small",
            theme_text_color="Custom",
            text_color=get_color_from_hex("#e8e8f0"),
            adaptive_height=True,
        ))
        model_card.add_widget(MDDivider())

        self.inavi_model_field = MDTextField(
            mode="outlined",
            size_hint_y=None,
            height=dp(48),
        )
        self.inavi_model_field.hint_text = "모델명 입력 (예: INAVI_X1)"
        model_card.add_widget(self.inavi_model_field)

        self.inavi_model_info = MDLabel(
            text="모델을 입력하고 조회 버튼을 누르세요",
            font_style="Body", role="small",
            theme_text_color="Custom",
            text_color=get_color_from_hex("#8888a8"),
            adaptive_height=True,
        )
        model_card.add_widget(self.inavi_model_info)
        content.add_widget(model_card)

        # Fetch button
        fetch_btn = MDButton(
            MDButtonText(text="📡  버전 조회"),
            style="filled",
            size_hint_x=1,
            on_release=lambda x: self._inavi_fetch(),
        )
        content.add_widget(fetch_btn)

        # Progress card
        prog_card = MDCard(
            style="elevated",
            md_bg_color=get_color_from_hex("#1a1a2e"),
            radius=[dp(16)],
            padding=[dp(16)],
            size_hint_y=None,
            orientation="vertical",
            spacing=dp(8),
        )
        prog_card.height = dp(100)
        prog_card.add_widget(MDLabel(
            text="[b]다운로드 진행[/b]", markup=True,
            font_style="Title", role="small",
            theme_text_color="Custom",
            text_color=get_color_from_hex("#e8e8f0"),
            adaptive_height=True,
        ))
        self.inavi_progress_bar = MDLinearProgressIndicator(
            value=0, size_hint_y=None, height=dp(6),
        )
        prog_card.add_widget(self.inavi_progress_bar)
        self.inavi_status_label = MDLabel(
            text="대기 중",
            font_style="Body", role="small",
            theme_text_color="Custom",
            text_color=get_color_from_hex("#8888a8"),
            adaptive_height=True,
        )
        prog_card.add_widget(self.inavi_status_label)
        content.add_widget(prog_card)

        # Download button
        dl_btn = MDButton(
            MDButtonText(text="⬇  다운로드 시작"),
            style="filled",
            size_hint_x=1,
            on_release=lambda x: self._inavi_download(),
        )
        content.add_widget(dl_btn)

    def _inavi_fetch(self):
        model = self.inavi_model_field.text.strip()
        if not model:
            self._show_snack("모델명을 입력하세요")
            return
        self._inavi_model = model
        self.inavi_model_info.text = "조회 중..."
        threading.Thread(target=self._inavi_fetch_bg, args=(model,), daemon=True).start()

    def _inavi_fetch_bg(self, model):
        versions = inavi_fetch_versions(model)
        self._inavi_versions = versions
        def update(dt):
            if versions and "error" in versions[0]:
                self.inavi_model_info.text = f"조회 실패: {versions[0]['error']}"
            elif versions:
                self.inavi_model_info.text = f"{len(versions)}개 버전 (최신: v{versions[0]['ServiceVersion']})"
            else:
                self.inavi_model_info.text = "버전 정보 없음"
        Clock.schedule_once(update, 0)

    def _inavi_download(self):
        if not self._inavi_versions or "error" in self._inavi_versions[0]:
            self._show_snack("먼저 버전을 조회하세요")
            return
        self._abort = False
        ver = self._inavi_versions[0]
        base_dir = self._get_download_dir()
        threading.Thread(
            target=self._inavi_dl_bg,
            args=(self._inavi_model, ver, base_dir),
            daemon=True,
        ).start()

    def _inavi_dl_bg(self, model, ver, dest):
        sv = ver["ServiceVersion"]
        entries = inavi_fetch_xml_list(model, sv)
        total = max(len(entries), 1)
        done = 0
        failed = 0

        def dl_one(entry):
            nonlocal done, failed
            if self._abort:
                return
            url = f"{INAVI_CDN_BASE}/{entry['VersionPath']}/{entry['FilePath']}/{entry['FileName']}"
            ep = entry.get("ExtractPath", "")
            td = os.path.join(dest, ep) if ep else dest
            os.makedirs(td, exist_ok=True)
            fp = os.path.join(td, entry["FileName"])
            try:
                resp = requests.get(url, stream=True, timeout=60)
                resp.raise_for_status()
                with open(fp, 'wb') as f:
                    for chunk in resp.iter_content(8192):
                        if self._abort:
                            return
                        f.write(chunk)
                if fp.endswith('.zip'):
                    try:
                        with zipfile.ZipFile(fp) as zf:
                            zf.extractall(td)
                        os.remove(fp)
                    except Exception:
                        pass
                done += 1
            except Exception:
                failed += 1
            Clock.schedule_once(lambda dt: self._update_inavi_prog(done, failed, total), 0)

        with ThreadPoolExecutor(max_workers=self.max_concurrent) as pool:
            list(pool.map(dl_one, entries))

        Clock.schedule_once(lambda dt: self._inavi_complete(done, failed, total), 0)

    def _update_inavi_prog(self, done, failed, total):
        pct = (done + failed) / total * 100
        self.inavi_progress_bar.value = pct
        self.inavi_status_label.text = f"다운로드: {done}/{total} (실패 {failed})"

    def _inavi_complete(self, done, failed, total):
        self.inavi_progress_bar.value = 100
        self.inavi_status_label.text = f"완료! {done}개 설치 / {failed}개 실패"
        self._show_snack(f"iNavi 다운로드 완료: {done}/{total}")

    # ─── Atlan Tab ────────────────────────────────────────
    def _build_atlan_tab(self):
        content = self.root.ids.atlan_content

        title = MDLabel(
            text="[b]🗺  아틀란 다운로더[/b]",
            markup=True,
            font_style="Headline",
            role="small",
            theme_text_color="Custom",
            text_color=get_color_from_hex("#7c5cff"),
            halign="center",
            adaptive_height=True,
        )
        content.add_widget(title)

        subtitle = MDLabel(
            text="아틀란 내비게이션 맵 다운로드 & 설치",
            font_style="Body",
            role="medium",
            theme_text_color="Custom",
            text_color=get_color_from_hex("#8888a8"),
            halign="center",
            adaptive_height=True,
        )
        content.add_widget(subtitle)

        model_card = MDCard(
            style="elevated",
            md_bg_color=get_color_from_hex("#1a1a2e"),
            radius=[dp(16)],
            padding=[dp(16)],
            size_hint_y=None,
            orientation="vertical",
            spacing=dp(8),
        )
        model_card.height = dp(130)

        model_card.add_widget(MDLabel(
            text="[b]기기 선택[/b]", markup=True,
            font_style="Title", role="small",
            theme_text_color="Custom",
            text_color=get_color_from_hex("#e8e8f0"),
            adaptive_height=True,
        ))
        model_card.add_widget(MDDivider())

        self.atlan_model_field = MDTextField(
            mode="outlined",
            size_hint_y=None,
            height=dp(48),
        )
        self.atlan_model_field.hint_text = "기기명 입력 (예: Finedrive-Q100BLACK)"
        model_card.add_widget(self.atlan_model_field)

        self.atlan_model_info = MDLabel(
            text="기기명을 입력하고 조회하세요",
            font_style="Body", role="small",
            theme_text_color="Custom",
            text_color=get_color_from_hex("#8888a8"),
            adaptive_height=True,
        )
        model_card.add_widget(self.atlan_model_info)
        content.add_widget(model_card)

        fetch_btn = MDButton(
            MDButtonText(text="📡  버전 조회"),
            style="filled",
            size_hint_x=1,
            on_release=lambda x: self._atlan_fetch(),
        )
        content.add_widget(fetch_btn)

        # Mode selection
        mode_card = MDCard(
            style="elevated",
            md_bg_color=get_color_from_hex("#1a1a2e"),
            radius=[dp(16)],
            padding=[dp(16)],
            size_hint_y=None,
            height=dp(60),
            orientation="horizontal",
        )
        self.atlan_mode_chip_final = MDChip(
            MDChipText(text="최종버전"),
            type="filter",
            on_release=lambda x: self._set_atlan_mode("final"),
        )
        self.atlan_mode_chip_latest = MDChip(
            MDChipText(text="최신버전"),
            type="filter",
            selected=True,
            on_release=lambda x: self._set_atlan_mode("latest"),
        )
        mode_card.add_widget(self.atlan_mode_chip_final)
        mode_card.add_widget(self.atlan_mode_chip_latest)
        content.add_widget(mode_card)
        self._atlan_mode = "latest"

        # Progress
        prog_card = MDCard(
            style="elevated",
            md_bg_color=get_color_from_hex("#1a1a2e"),
            radius=[dp(16)],
            padding=[dp(16)],
            size_hint_y=None,
            orientation="vertical",
            spacing=dp(8),
        )
        prog_card.height = dp(130)
        prog_card.add_widget(MDLabel(
            text="[b]진행 상태[/b]", markup=True,
            font_style="Title", role="small",
            theme_text_color="Custom",
            text_color=get_color_from_hex("#e8e8f0"),
            adaptive_height=True,
        ))
        self.atlan_dl_bar = MDLinearProgressIndicator(
            value=0, size_hint_y=None, height=dp(6),
        )
        prog_card.add_widget(self.atlan_dl_bar)
        self.atlan_dl_label = MDLabel(
            text="다운로드: 대기",
            font_style="Body", role="small",
            theme_text_color="Custom",
            text_color=get_color_from_hex("#8888a8"),
            adaptive_height=True,
        )
        prog_card.add_widget(self.atlan_dl_label)
        self.atlan_inst_bar = MDLinearProgressIndicator(
            value=0, size_hint_y=None, height=dp(6),
        )
        prog_card.add_widget(self.atlan_inst_bar)
        self.atlan_inst_label = MDLabel(
            text="설치: 대기",
            font_style="Body", role="small",
            theme_text_color="Custom",
            text_color=get_color_from_hex("#8888a8"),
            adaptive_height=True,
        )
        prog_card.add_widget(self.atlan_inst_label)
        content.add_widget(prog_card)

        dl_btn = MDButton(
            MDButtonText(text="⬇  업데이트 시작"),
            style="filled",
            size_hint_x=1,
            on_release=lambda x: self._atlan_download(),
        )
        content.add_widget(dl_btn)

    def _set_atlan_mode(self, mode):
        self._atlan_mode = mode

    def _atlan_fetch(self):
        model = self.atlan_model_field.text.strip()
        if not model:
            self._show_snack("기기명을 입력하세요")
            return
        self.atlan_model_info.text = "조회 중..."
        threading.Thread(target=self._atlan_fetch_bg, args=(model,), daemon=True).start()

    def _atlan_fetch_bg(self, model):
        m, s = atlan_fetch_version(model)
        self._atlan_main, self._atlan_sub = m, s
        lm, ls = atlan_fetch_version(ATLAN_LATEST_REF)
        self._atlan_latest_main, self._atlan_latest_sub = lm, ls
        def update(dt):
            if m is None:
                self.atlan_model_info.text = "버전 조회 실패"
            else:
                txt = f"최종: {m}.{s}"
                if lm:
                    txt += f"  |  최신: {lm}.{ls}"
                self.atlan_model_info.text = txt
        Clock.schedule_once(update, 0)

    def _atlan_download(self):
        if self._atlan_main is None:
            self._show_snack("먼저 버전을 조회하세요")
            return
        self._abort = False
        model = self.atlan_model_field.text.strip()
        dest = self._get_download_dir()
        threading.Thread(
            target=self._atlan_dl_bg,
            args=(model, dest),
            daemon=True,
        ).start()

    def _atlan_dl_bg(self, model, dest):
        m, s = self._atlan_main, self._atlan_sub
        info = atlan_fetch_modelinfo(model, m, s)
        if "error" in info:
            Clock.schedule_once(lambda dt: self._show_snack(f"조회 실패: {info['error']}"), 0)
            return

        packages = info["packages"]
        domain = info["domain"]
        om = self._atlan_latest_main if self._atlan_mode == "latest" else None
        os_ = self._atlan_latest_sub if self._atlan_mode == "latest" else None
        am, bs = om or m, os_ or s

        total = max(len(packages), 1)
        done = 0
        failed = 0
        extracted = 0
        dest_dir = os.path.join(dest, re.sub(r'[\\/:*?"<>|]', '_', model))
        os.makedirs(dest_dir, exist_ok=True)

        def dl_one(pkg):
            nonlocal done, failed, extracted
            if self._abort:
                return
            name = pkg["name"]
            url = f"{domain}/release/navi/data/{am}/{bs}/{name}_{am}_{bs}.zip"
            zp = os.path.join(dest_dir, f"{name}.zip")
            try:
                resp = requests.get(url, stream=True, timeout=120)
                resp.raise_for_status()
                with open(zp, 'wb') as f:
                    for chunk in resp.iter_content(8192):
                        if self._abort:
                            return
                        f.write(chunk)
                done += 1
                try:
                    with zipfile.ZipFile(zp) as zf:
                        zf.extractall(dest_dir)
                    os.remove(zp)
                    extracted += 1
                except Exception:
                    pass
            except Exception:
                failed += 1
            Clock.schedule_once(lambda dt: self._update_atlan(done, failed, extracted, total), 0)

        with ThreadPoolExecutor(max_workers=self.max_concurrent) as pool:
            list(pool.map(dl_one, packages))

        Clock.schedule_once(lambda dt: self._atlan_complete(done, failed, extracted, total), 0)

    def _update_atlan(self, done, failed, extracted, total):
        self.atlan_dl_bar.value = (done + failed) / total * 100
        self.atlan_dl_label.text = f"다운로드: {done}/{total} (실패 {failed})"
        self.atlan_inst_bar.value = extracted / total * 100
        self.atlan_inst_label.text = f"설치: {extracted}/{total}"

    def _atlan_complete(self, done, failed, extracted, total):
        self.atlan_dl_bar.value = 100
        self.atlan_inst_bar.value = 100
        self.atlan_dl_label.text = f"완료! {done}개 / 실패 {failed}개"
        self.atlan_inst_label.text = f"설치 완료: {extracted}개"
        self._show_snack(f"아틀란 다운로드 완료: {done}/{total}")

    # ─── Settings Tab ─────────────────────────────────────
    def _build_settings_tab(self):
        content = self.root.ids.settings_content

        title = MDLabel(
            text="[b]⚙  설정[/b]",
            markup=True,
            font_style="Headline",
            role="small",
            theme_text_color="Custom",
            text_color=get_color_from_hex("#e8e8f0"),
            halign="center",
            adaptive_height=True,
        )
        content.add_widget(title)

        card = MDCard(
            style="elevated",
            md_bg_color=get_color_from_hex("#1a1a2e"),
            radius=[dp(16)],
            padding=[dp(16)],
            size_hint_y=None,
            orientation="vertical",
            spacing=dp(12),
        )
        card.height = dp(120)
        card.add_widget(MDLabel(
            text="[b]동시 다운로드 수[/b]", markup=True,
            font_style="Title", role="small",
            theme_text_color="Custom",
            text_color=get_color_from_hex("#e8e8f0"),
            adaptive_height=True,
        ))
        self.concurrent_label = MDLabel(
            text=f"{self.max_concurrent}개",
            font_style="Headline", role="small",
            theme_text_color="Custom",
            text_color=get_color_from_hex("#4f7cff"),
            halign="center",
            adaptive_height=True,
        )
        card.add_widget(self.concurrent_label)

        slider = MDSlider(
            MDSliderHandle(),
            min=1, max=64, value=self.max_concurrent,
            step=1,
            size_hint_y=None, height=dp(40),
        )
        slider.bind(value=self._on_concurrent)
        card.add_widget(slider)
        content.add_widget(card)

        info_card = MDCard(
            style="elevated",
            md_bg_color=get_color_from_hex("#1a1a2e"),
            radius=[dp(16)],
            padding=[dp(16)],
            size_hint_y=None,
            orientation="vertical",
        )
        info_card.height = dp(140)
        info_card.add_widget(MDLabel(
            text=(
                "[b]Navi Downloader v2.0[/b]\n"
                "아이나비 & 아틀란 통합 다운로더\n\n"
                f"아이나비: {len(INAVI_MODELS)}종+\n"
                f"아틀란: {len(ATLAN_DEVICES)}종+"
            ),
            markup=True,
            font_style="Body", role="medium",
            theme_text_color="Custom",
            text_color=get_color_from_hex("#8888a8"),
            adaptive_height=True,
        ))
        content.add_widget(info_card)

    def _on_concurrent(self, slider, val):
        self.max_concurrent = int(val)
        self.concurrent_label.text = f"{int(val)}개"

    # ─── Helpers ──────────────────────────────────────────
    def _get_download_dir(self):
        try:
            from android.storage import primary_external_storage_path
            base = primary_external_storage_path()
        except ImportError:
            base = os.path.expanduser("~/Downloads")
        d = os.path.join(base, "NaviDownloader")
        os.makedirs(d, exist_ok=True)
        return d

    def _show_snack(self, text):
        MDSnackbar(
            MDSnackbarText(text=text),
            y=dp(24),
            pos_hint={"center_x": 0.5},
            size_hint_x=0.9,
        ).open()


if __name__ == "__main__":
    NaviDownloaderApp().run()
