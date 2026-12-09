package com.navidownloader.data.api

import com.navidownloader.data.model.DownloadItem
import com.navidownloader.data.model.INaviDataSet
import com.navidownloader.data.model.INaviVersion
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.FormBody
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit
import javax.xml.parsers.DocumentBuilderFactory

object INaviApi {
    private const val VER_LIST_URL = "http://www.inavi.com/_Menu/iNaviManager/Note/GetVerList.asp"
    private const val ARCAS_URL = "http://www.inavi.com/_Menu/iNaviManager/_Arcas"
    private const val DOWNLOAD_BASE = "http://dn.cdn1.inavi.com/_IDNS_Data"
    const val MODEL_IMAGE_URL = "http://img.inavi.com/Images/product/manager/%s_L.bmp"

    private const val TYPE = "4369EA1CF15BEEAA0402F7"
    private const val AGENT_FLAG = "9B2BC0AFBE873F817F7531FD9658C7D993ACBC91F5A1"
    private const val MEMBER_CODE = "8A6BCE9DB508F0A6EE6374"

    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .build()

    suspend fun fetchVersions(modelCode: String): List<INaviVersion> = withContext(Dispatchers.IO) {
        val body = FormBody.Builder()
            .add("Type", TYPE)
            .add("UserID", "")
            .add("ProductCode", modelCode)
            .add("AgentFlag", AGENT_FLAG)
            .add("MemberCode", MEMBER_CODE)
            .add("AppVersion", "")
            .add("AppBuildVersion", "")
            .build()

        val request = Request.Builder()
            .url(VER_LIST_URL)
            .post(body)
            .header("User-Agent", "iNaviManager/1.0")
            .build()

        val response = client.newCall(request).execute()
        val xml = response.body?.string() ?: throw Exception("Empty response")
        parseVersionsXml(xml)
    }

    private fun parseVersionsXml(xml: String): List<INaviVersion> {
        val versions = mutableListOf<INaviVersion>()
        try {
            val factory = DocumentBuilderFactory.newInstance()
            factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true)
            val builder = factory.newDocumentBuilder()
            val doc = builder.parse(xml.byteInputStream())
            val nodes = doc.getElementsByTagName("Version")
            for (i in 0 until nodes.length) {
                val node = nodes.item(i)
                val attrs = node.attributes
                versions.add(
                    INaviVersion(
                        serviceVersion = attrs.getNamedItem("ServiceVersion")?.nodeValue ?: "",
                        memory = attrs.getNamedItem("Memory")?.nodeValue ?: "",
                        serviceDate = attrs.getNamedItem("ServiceDate")?.nodeValue ?: "",
                        mapVer = attrs.getNamedItem("MapVer")?.nodeValue ?: "",
                        recentData = attrs.getNamedItem("RecentData")?.nodeValue == "1"
                    )
                )
            }
        } catch (_: Exception) {
            val regex = Regex("""ServiceVersion="([^"]*)".*?Memory="([^"]*)".*?ServiceDate="([^"]*)".*?MapVer="([^"]*)"(?:.*?RecentData="([^"]*)")?""")
            regex.findAll(xml).forEach { match ->
                versions.add(
                    INaviVersion(
                        serviceVersion = match.groupValues[1],
                        memory = match.groupValues[2],
                        serviceDate = match.groupValues[3],
                        mapVer = match.groupValues[4],
                        recentData = match.groupValues.getOrNull(5) == "1"
                    )
                )
            }
        }
        return versions
    }

    suspend fun fetchDataSets(
        modelCode: String,
        serviceVersion: String,
        memory: String
    ): List<INaviDataSet> = withContext(Dispatchers.IO) {
        val body = FormBody.Builder()
            .add("Type", TYPE)
            .add("UserID", "")
            .add("ProductCode", modelCode)
            .add("ServiceVersion", serviceVersion)
            .add("Memory", memory)
            .add("AgentFlag", AGENT_FLAG)
            .add("MemberCode", MEMBER_CODE)
            .build()

        val request = Request.Builder()
            .url(ARCAS_URL)
            .post(body)
            .header("User-Agent", "iNaviManager/1.0")
            .build()

        val response = client.newCall(request).execute()
        val xml = response.body?.string() ?: throw Exception("Empty response")
        parseDataSetsXml(xml)
    }

    private fun parseDataSetsXml(xml: String): List<INaviDataSet> {
        val dataSets = mutableListOf<INaviDataSet>()
        val regex = Regex(
            """VersionPath="([^"]*)".*?FilePath="([^"]*)".*?FileName="([^"]*)".*?ExtractPath="([^"]*)".*?ServiceVersion="([^"]*)"(?:.*?Memory="([^"]*)")?"""
        )
        regex.findAll(xml).forEach { match ->
            dataSets.add(
                INaviDataSet(
                    versionPath = match.groupValues[1],
                    filePath = match.groupValues[2],
                    fileName = match.groupValues[3],
                    extractPath = match.groupValues[4],
                    serviceVersion = match.groupValues[5],
                    memory = match.groupValues.getOrNull(6) ?: ""
                )
            )
        }
        return dataSets
    }

    fun buildDownloadItems(dataSets: List<INaviDataSet>): List<DownloadItem> {
        return dataSets.map { ds ->
            val url = "$DOWNLOAD_BASE/${ds.versionPath}/${ds.filePath}/${ds.fileName}"
            DownloadItem(
                name = ds.fileName,
                url = url,
                extractPath = ds.extractPath
            )
        }
    }
}
