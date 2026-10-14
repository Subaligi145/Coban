package com.coban.app.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CampusRulesTest {

    @Test
    fun `accepts only edu tr school emails`() {
        assertTrue(SchoolEmail.isSchoolEmail("ad.soyad@ogr.itu.edu.tr"))
        assertTrue(SchoolEmail.isSchoolEmail("  Ali@METU.EDU.TR "))
        assertFalse(SchoolEmail.isSchoolEmail("ali@gmail.com"))
        assertFalse(SchoolEmail.isSchoolEmail("ali@edu.tr.gmail.com"))
        // Alan adı olmadan yalnızca "edu.tr" bir okul değil.
        assertFalse(SchoolEmail.isSchoolEmail("ali@edu.tr"))
        assertFalse(SchoolEmail.isSchoolEmail(null))
    }

    @Test
    fun `school domain drops student subdomains`() {
        assertEquals("itu.edu.tr", SchoolEmail.schoolDomain("ad@ogr.itu.edu.tr"))
        assertEquals("yildiz.edu.tr", SchoolEmail.schoolDomain("ad@std.yildiz.edu.tr"))
        assertEquals("metu.edu.tr", SchoolEmail.schoolDomain("ad@metu.edu.tr"))
        assertNull(SchoolEmail.schoolDomain("ad@gmail.com"))
    }

    @Test
    fun `a student must have verified their school email`() {
        assertTrue(StudentStatus("ad@ogr.itu.edu.tr", emailVerified = true).isVerifiedStudent)
        assertFalse(StudentStatus("ad@ogr.itu.edu.tr", emailVerified = false).isVerifiedStudent)
        assertFalse(StudentStatus("ad@gmail.com", emailVerified = true).isVerifiedStudent)
    }

    @Test
    fun `recognises eduroam and rejects look-alike hotspots`() {
        assertEquals(CampusNetworkStatus.OnEduroam, CampusRules.evaluate("\"eduroam\"", isEnterprise = true))
        // Android 12 öncesi: güvenlik türü bilinmez, yalnızca ad denetlenir.
        assertEquals(CampusNetworkStatus.OnEduroam, CampusRules.evaluate("eduroam", isEnterprise = null))
        assertEquals(CampusNetworkStatus.NotEnterprise, CampusRules.evaluate("\"eduroam\"", isEnterprise = false))
        assertEquals(CampusNetworkStatus.NotOnEduroam, CampusRules.evaluate("\"eduroam-guest\"", isEnterprise = true))
        assertEquals(CampusNetworkStatus.NotOnEduroam, CampusRules.evaluate("<unknown ssid>", isEnterprise = null))
        assertEquals(CampusNetworkStatus.NotOnEduroam, CampusRules.evaluate(null, isEnterprise = null))
    }
}
