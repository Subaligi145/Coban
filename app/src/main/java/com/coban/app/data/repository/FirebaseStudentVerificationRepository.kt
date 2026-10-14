package com.coban.app.data.repository

import com.coban.app.domain.model.SchoolEmail
import com.coban.app.domain.model.StudentStatus
import com.coban.app.domain.repository.StudentVerificationRepository
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthRecentLoginRequiredException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import kotlinx.coroutines.tasks.await
import javax.inject.Inject

class FirebaseStudentVerificationRepository @Inject constructor(
    private val firebaseAuth: FirebaseAuth
) : StudentVerificationRepository {

    override suspend fun refresh(): Result<StudentStatus> = runCatching {
        val user = checkNotNull(firebaseAuth.currentUser) { "Giriş yapılmamış" }
        try {
            user.reload().await()
        } catch (e: FirebaseAuthInvalidUserException) {
            // Hesabın e-postası okul adresiyle değişince Firebase eski oturumu kapatır.
            firebaseAuth.signOut()
            error("E-postan okul adresinle güncellendi. Okul e-postan ve aynı şifrenle tekrar giriş yap.")
        }
        val refreshed = checkNotNull(firebaseAuth.currentUser)
        val status = StudentStatus(email = refreshed.email, emailVerified = refreshed.isEmailVerified)
        if (status.isVerifiedStudent) refreshed.getIdToken(true).await()
        status
    }

    override suspend fun sendVerification(schoolEmail: String): Result<Unit> = runCatching {
        val user = checkNotNull(firebaseAuth.currentUser) { "Giriş yapılmamış" }
        val email = SchoolEmail.normalize(schoolEmail)
        require(SchoolEmail.isSchoolEmail(email)) { "Okul e-postası .edu.tr ile bitmeli" }
        try {
            if (user.email.equals(email, ignoreCase = true)) {
                user.sendEmailVerification().await()
            } else {
                user.verifyBeforeUpdateEmail(email).await()
            }
        } catch (e: FirebaseAuthRecentLoginRequiredException) {
            error("Güvenlik için çıkış yapıp tekrar giriş yap, sonra yeniden dene.")
        } catch (e: FirebaseAuthUserCollisionException) {
            error("Bu okul e-postası başka bir Çoban hesabında kullanılıyor.")
        }
        Unit
    }
}
