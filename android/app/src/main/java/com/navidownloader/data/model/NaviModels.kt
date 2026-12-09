package com.navidownloader.data.model

data class DeviceModel(
    val code: String,
    val displayName: String,
    val brand: Brand
)

enum class Brand(val displayName: String) {
    INAVI("아이나비"),
    ATLAN("아틀란")
}

data class INaviVersion(
    val serviceVersion: String,
    val memory: String = "",
    val serviceDate: String = "",
    val mapVer: String = "",
    val recentData: Boolean = false
)

data class INaviDataSet(
    val versionPath: String,
    val filePath: String,
    val fileName: String,
    val extractPath: String,
    val serviceVersion: String,
    val memory: String = ""
)

data class AtlanVersionInfo(
    val mainVer: Int,
    val subVer: Int
)

data class AtlanPackage(
    val name: String,
    val flags: String = "",
    val version: String = "",
    val distType: String = ""
)

data class AtlanModelInfo(
    val domain: String,
    val packages: List<AtlanPackage>
)

data class DownloadItem(
    val name: String,
    val url: String,
    val extractPath: String = "",
    val size: Long = 0L
)

data class DownloadProgress(
    val item: DownloadItem,
    val bytesDownloaded: Long = 0L,
    val totalBytes: Long = 0L,
    val status: DownloadStatus = DownloadStatus.PENDING
)

enum class DownloadStatus {
    PENDING, DOWNLOADING, EXTRACTING, COMPLETED, FAILED, STOPPED
}

data class DownloadState(
    val items: List<DownloadProgress> = emptyList(),
    val isRunning: Boolean = false,
    val overallProgress: Float = 0f,
    val speedBytesPerSec: Long = 0L,
    val completedCount: Int = 0,
    val failedCount: Int = 0
)

object INaviDevices {
    val models = listOf(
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
        "INAVI_M1000", "INAVI_LS1000T", "INAVI_V10", "INAVI_NP700D",
        "INAVI_KP850", "INAVI_KP850S", "INAVI_MX", "INAVI_CUBE_HD",
        "INAVI_X1CUBE_F",
        "ONX310", "ONX510", "ONB300", "ONBIP5000", "ONBM150",
        "ONM420", "ONM430", "ONM4300", "ONM450", "ONM4500", "ONM490",
        "ONM495", "ONM4650_M4655", "ONSC8000", "ONLPH1000", "ONM3",
        "ACEPLUS", "B300", "ES100", "ES100PLUS", "ES200",
        "G1PLUS", "PROPLUS", "UPPLUS", "SMART", "STAR", "PRO3",
        "Air_A", "Air_I", "MOBIONE", "MUTO7", "N110", "NOVOGO",
        "LUXIAN", "SEN100", "UBISTAR", "T300", "T500",
        "HN2300", "HN2700", "HN3000", "HN3300", "SHERPA",
        "N70T_TPEG", "X2FLASH", "X7SD", "X2AIO", "X7SE", "X7ME",
        "X7MEPLUS", "X7MEPLUS8", "S8000", "Z806",
        "SY_C30", "SY_X15", "SY_E10", "SY_Y45", "SY_Q25",
        "SY_J10", "SY_Y46", "SY_Q26",
        "KG_U10", "KG_J11", "KG_E13", "KG_J12", "KG_O10",
        "KG_J14", "KG_U11", "KG_U12", "KG_J16", "KG_J17",
        "KG_J15", "KG_Q30", "KG_J50", "KG_J51", "KG_J70",
        "KG_J71", "KG_U13"
    ).map { DeviceModel(it, it.replace("_", " "), Brand.INAVI) }
}

object AtlanDeviceTypes {
    val LATEST_REF_TYPE = "Finedrive-Q100BLACK"

    fun isUnsupportedForLatest(support: String): Boolean {
        return support == "ATLAN" || "CL" in support
    }
}
