package com.navidownloader.data.api

import com.navidownloader.data.model.AtlanModelInfo
import com.navidownloader.data.model.AtlanPackage
import com.navidownloader.data.model.AtlanVersionInfo
import com.navidownloader.data.model.DownloadItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

object AtlanApi {
    private const val CONFIG_URL = "http://aumapp.atlan.co.kr/aum_ver01/adt_conf.asp"
    private const val MODEL_INFO_BASE = "http://setting.atlan.co.kr/release/navi/data"
    private const val DOWNLOAD_BASE = "http://newatlan.ofscdn.com/release/navi/data"
    const val MODEL_IMAGE_URL = "http://img.atlan.co.kr/_img/desktop_model/%s.bmp"
    const val LATEST_REF_TYPE = "Finedrive-Q100BLACK"

    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .build()

    private fun httpGet(url: String): String {
        val request = Request.Builder().url(url).build()
        val response = client.newCall(request).execute()
        return response.body?.string() ?: throw Exception("Empty response")
    }

    suspend fun fetchVersion(deviceType: String): AtlanVersionInfo = withContext(Dispatchers.IO) {
        val url = "$CONFIG_URL?dtype=$deviceType"
        val text = httpGet(url)
        val mainVer = Regex("""main_ver=(\d+)""").find(text)?.groupValues?.get(1)?.toIntOrNull()
            ?: throw Exception("Cannot parse main_ver")
        val subVer = Regex("""sub_ver=(\d+)""").find(text)?.groupValues?.get(1)?.toIntOrNull()
            ?: throw Exception("Cannot parse sub_ver")
        AtlanVersionInfo(mainVer, subVer)
    }

    suspend fun fetchModelInfo(
        deviceType: String,
        mainVer: Int
    ): AtlanModelInfo = withContext(Dispatchers.IO) {
        val url = "$MODEL_INFO_BASE/$mainVer/modelinfo/${deviceType}_INFO.txt"
        val text = httpGet(url)
        parseModelInfo(text)
    }

    private fun parseModelInfo(text: String): AtlanModelInfo {
        val lines = text.lines()
        var domain = ""
        val packages = mutableListOf<AtlanPackage>()
        var inPackageList = false
        var pkgCount = 0

        for (line in lines) {
            val trimmed = line.trim()
            if (trimmed.startsWith("DOMAIN=")) {
                domain = trimmed.substringAfter("DOMAIN=")
            } else if (trimmed.startsWith("PKG_COUNT=")) {
                pkgCount = trimmed.substringAfter("PKG_COUNT=").toIntOrNull() ?: 0
                inPackageList = true
            } else if (inPackageList && trimmed.matches(Regex("""\d{8}_\d{8}"""))) {
                inPackageList = false
            } else if (inPackageList && trimmed.isNotBlank()) {
                val parts = trimmed.split(",")
                if (parts.isNotEmpty()) {
                    packages.add(
                        AtlanPackage(
                            name = parts[0].trim(),
                            flags = parts.getOrNull(1)?.trim() ?: "",
                            version = parts.getOrNull(2)?.trim() ?: "",
                            distType = parts.getOrNull(3)?.trim() ?: ""
                        )
                    )
                }
            }
        }
        return AtlanModelInfo(domain = domain, packages = packages)
    }

    fun buildDownloadUrls(
        modelInfo: AtlanModelInfo,
        mainVer: Int,
        subVer: Int,
        overrideMainVer: Int? = null,
        overrideSubVer: Int? = null
    ): List<DownloadItem> {
        val mv = overrideMainVer ?: mainVer
        val sv = overrideSubVer ?: subVer
        val base = if (modelInfo.domain.isNotBlank()) modelInfo.domain else DOWNLOAD_BASE
        return modelInfo.packages.map { pkg ->
            val fileName = "${pkg.name}_${mv}_${sv}.zip"
            val url = "$base/release/navi/data/$mv/$sv/$fileName"
            DownloadItem(name = fileName, url = url)
        }
    }
}
