package com.coban.app.domain.repository

import com.coban.app.domain.model.SofraMode
import com.coban.app.domain.model.SofraRoom
import kotlinx.coroutines.flow.Flow

interface SofraRepository {
    // Yeni sofra kurar ve masada sesli okunacak oda kodunu döner. campusOnly ise kurucunun
    // doğrulanmış öğrenci olduğu ve eduroam'da olduğu önceden denetlenmiş olmalı.
    suspend fun createRoom(mode: SofraMode, stake: String, targetMinutes: Int, campusOnly: Boolean): Result<String>

    // Kod geçersizse null; değilse odanın kampüs sofrası olup olmadığı. Katılmadan önce
    // eduroam/öğrenci şartlarını denetleyebilmek için.
    suspend fun isCampusOnly(code: String): Boolean?

    suspend fun joinRoom(code: String): Result<Unit>

    // Oda silinmişse ya da kod geçersizse null yayar.
    fun observeRoom(code: String): Flow<SofraRoom?>

    suspend fun setPhoneDown(code: String, phoneDown: Boolean)

    // Yalnızca ev sahibi; herkesin telefonu aşağıdayken (SofraRules.canStart) çağrılır.
    suspend fun startSession(code: String)

    // Aktif oturumda telefon kaldırıldığında ya da uygulamadan çıkıldığında çağrılır.
    // Hesap henüz kimsede değilse bu kullanıcıya yazılır.
    suspend fun reportLift(code: String)

    // Hedef süre dolunca masadaki herhangi bir üye çağırabilir.
    suspend fun finishSession(code: String)

    suspend fun leaveRoom(code: String)
}
