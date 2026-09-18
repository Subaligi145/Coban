package com.coban.app.domain.notification

// Adım 6'da Firebase Cloud Messaging ile gerçek bir uygulamaya bağlanacak.
interface AccountabilityNotifier {
    suspend fun notifySessionBroken(sessionId: Long)
}
