package com.coban.app.ui.deepfocus

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.coban.app.ui.MainActivity
import com.coban.app.ui.theme.CobanTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class DeepFocusLockActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val sessionId = intent.getLongExtra(EXTRA_SESSION_ID, -1L)
        setContent {
            CobanTheme {
                DeepFocusLockScreen(
                    sessionId = sessionId,
                    onReturnToCoban = { returnToCoban() }
                )
            }
        }
    }

    private fun returnToCoban() {
        val intent = Intent(this, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }
        startActivity(intent)
        finish()
    }

    companion object {
        const val EXTRA_SESSION_ID = "extra_session_id"
    }
}
