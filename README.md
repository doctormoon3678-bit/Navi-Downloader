# 🧭 Navi Downloader

**아이나비 & 아틀란 통합 내비게이션 맵 다운로더**

두 개의 내비게이션 맵 다운로더(아이나비, 아틀란)를 하나의 프리미엄 UI 앱으로 통합한 프로젝트입니다.

## ✨ 주요 기능

- **아이나비 (iNavi)** - 100종 이상의 기기 지원, 맵/앱 다운로드
- **아틀란 (Atlan)** - 413종+ 기기 지원, 최종버전/최신버전 선택 가능
- **프리미엄 UI** - 다크 테마, 글라스 카드, 애니메이션 프로그레스바
- **동시 다운로드** - 1~64개 동시 다운로드 지원
- **크로스 플랫폼** - Windows (데스크톱) + Android (모바일)

## 🖥️ 데스크톱 버전 (Windows/macOS/Linux)

```bash
pip install -r requirements.txt
python navi_downloader.py
```

### 필요 패키지
- Python 3.10+
- customtkinter
- requests
- Pillow (선택사항 - 기기 이미지 표시용)

## 📱 Android 버전

`android-kivy/` 디렉토리에 Kivy/KivyMD 기반 Android 앱이 있습니다.

### 로컬 빌드
```bash
cd android-kivy
pip install buildozer
buildozer android debug
```

### GitHub Actions 자동 빌드
`v*` 태그를 푸시하면 자동으로 Windows EXE와 Android APK가 빌드됩니다:
```bash
git tag v2.0.0
git push origin v2.0.0
```

## 📦 프로젝트 구조

```
Navi-Downloader/
├── navi_downloader.py          # 데스크톱 (customtkinter)
├── requirements.txt            # Python 패키지
├── android-kivy/               # Android 앱
│   ├── main.py                 # Kivy/KivyMD 앱
│   ├── buildozer.spec          # Android 빌드 설정
│   ├── icon.png                # 앱 아이콘
│   └── presplash.png           # 스플래시 화면
└── .github/workflows/
    └── build.yml               # CI/CD 워크플로
```

## 🎨 UI 특징

- **다크 모드** - AMOLED 블랙 기반의 프리미엄 다크 테마
- **글라스 카드** - 반투명 블러 효과의 카드 UI
- **애니메이션** - 부드러운 프로그레스바, 탭 전환 효과
- **검색 가능한 드롭다운** - 수백 개 기기를 쉽게 검색
- **실시간 진행률** - 다운로드/설치 진행 상태 실시간 표시
