[app]
title = Navi Downloader
package.name = navidownloader
package.domain = com.navidownloader
source.dir = .
source.include_exts = py,png,jpg,kv,atlas,json
version = 2.0.0
requirements = python3,kivy==2.3.1,kivymd==2.0.1.dev0,materialyoucolor,exceptiongroup,asyncgui,asynckivy,requests,certifi,charset-normalizer,idna,urllib3,pillow
orientation = portrait
fullscreen = 0
android.permissions = INTERNET,WRITE_EXTERNAL_STORAGE,READ_EXTERNAL_STORAGE,MANAGE_EXTERNAL_STORAGE
android.api = 34
android.minapi = 24
android.ndk = 25b
android.accept_sdk_license = True
android.arch = arm64-v8a
p4a.branch = develop
icon.filename = %(source.dir)s/icon.png
presplash.filename = %(source.dir)s/presplash.png
android.presplash_color = #0f0f1a
