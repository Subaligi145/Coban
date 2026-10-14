package com.coban.app.domain.repository

import com.coban.app.domain.model.StudentStatus

interface StudentVerificationRepository {
    // Firebase'den güncel e-posta/doğrulama durumunu çeker; doğrulanmışsa oturum anahtarını
    // da yeniler ki firestore.rules yeni "email_verified" bilgisini görsün.
    suspend fun refresh(): Result<StudentStatus>

    // Okul e-postasına doğrulama bağlantısı yollar. Hesabın e-postası farklıysa bağlantıya
    // tıklandığında hesabın e-postası bu okul adresiyle değiştirilir.
    suspend fun sendVerification(schoolEmail: String): Result<Unit>
}
