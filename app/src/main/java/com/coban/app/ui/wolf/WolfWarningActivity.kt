package com.coban.app.ui.wolf

import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.coban.app.ui.theme.CobanTheme

class WolfWarningActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val targetPackageName = intent.getStringExtra(EXTRA_PACKAGE_NAME).orEmpty()
        val appName = resolveAppName(targetPackageName)
        setContent {
            CobanTheme {
                WolfWarningScreen(
                    appName = appName,
                    onContinue = { finish() },
                    onGoHome = {
                        val homeIntent = Intent(Intent.ACTION_MAIN).apply {
                            addCategory(Intent.CATEGORY_HOME)
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                        startActivity(homeIntent)
                        finish()
                    }
                )
            }
        }
    }

    private fun resolveAppName(targetPackageName: String): String =
        try {
            packageManager.getApplicationInfo(targetPackageName, 0).loadLabel(packageManager).toString()
        } catch (e: PackageManager.NameNotFoundException) {
            targetPackageName
        }

    companion object {
        const val EXTRA_PACKAGE_NAME = "extra_package_name"
    }
}
