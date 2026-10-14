package com.coban.app.domain.model

/**
 * Kampüs sofrası iki şart arar:
 *  - Kimlik: hesabın doğrulanmış bir .edu.tr e-postası olması (sunucuda, firestore.rules ile de denetlenir).
 *  - Konum: telefonun şu an eduroam'a bağlı olması (yalnızca cihazda denetlenebilir).
 */
data class StudentStatus(
    val email: String?,
    val emailVerified: Boolean
) {
    val isVerifiedStudent: Boolean
        get() = emailVerified && SchoolEmail.isSchoolEmail(email)

    val school: String?
        get() = if (isVerifiedStudent) SchoolEmail.schoolDomain(email) else null
}

object SchoolEmail {
    private val EMAIL_PATTERN = Regex("^[^@\\s]+@([a-z0-9-]+\\.)+edu\\.tr$")
    // Öğrenci adreslerinde sık görülen alt alan adları; okul adını gösterirken atılır.
    private val STUDENT_SUBDOMAINS = listOf("ogr.", "ogrenci.", "std.", "stu.", "student.", "st.")

    fun normalize(email: String): String = email.trim().lowercase()

    fun isSchoolEmail(email: String?): Boolean =
        email != null && EMAIL_PATTERN.matches(normalize(email))

    // "ad.soyad@ogr.itu.edu.tr" -> "itu.edu.tr"
    fun schoolDomain(email: String?): String? {
        if (!isSchoolEmail(email)) return null
        var domain = normalize(email!!).substringAfter('@')
        STUDENT_SUBDOMAINS.firstOrNull { domain.startsWith(it) }?.let { domain = domain.removePrefix(it) }
        return domain
    }
}

enum class CampusNetworkStatus(val message: String) {
    OnEduroam("eduroam'a bağlısın"),
    NotOnEduroam("Kampüs sofrası için eduroam'a bağlı olmalısın"),
    // Adı eduroam olan ama kurumsal (802.1X) doğrulama kullanmayan ağ: büyük ihtimalle sahte hotspot.
    NotEnterprise("Bu \"eduroam\" ağı gerçek kurumsal ağ gibi görünmüyor"),
    LocationPermissionMissing("Wi-Fi ağ adını görebilmek için konum izni gerekiyor"),
    LocationOff("Wi-Fi ağ adını görebilmek için konumu aç")
}

object CampusRules {
    const val EDUROAM_SSID = "eduroam"

    /**
     * @param ssid Android'in verdiği ham ağ adı (tırnaklı gelebilir, bilinmiyorsa "<unknown ssid>").
     * @param isEnterprise ağın 802.1X/EAP doğrulamalı olup olmadığı; Android 12 öncesinde
     *   öğrenilemediği için null gelir ve yalnızca ağ adına bakılır.
     */
    fun evaluate(ssid: String?, isEnterprise: Boolean?): CampusNetworkStatus {
        val name = ssid?.trim()?.removeSurrounding("\"")
        if (!name.equals(EDUROAM_SSID, ignoreCase = true)) return CampusNetworkStatus.NotOnEduroam
        if (isEnterprise == false) return CampusNetworkStatus.NotEnterprise
        return CampusNetworkStatus.OnEduroam
    }
}
