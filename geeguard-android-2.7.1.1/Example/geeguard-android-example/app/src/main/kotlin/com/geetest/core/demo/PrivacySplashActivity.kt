package com.geetest.core.demo

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.core.content.edit
import androidx.core.net.toUri

class PrivacySplashActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        installSplashScreen().setKeepOnScreenCondition {
            !isAgreementDecisionMade()
        }

        setContent {
            SplashScreenContent()
        }
    }

    private fun isAgreementDecisionMade(): Boolean {
        // Check SharedPreferences or your preferred storage
        return getSharedPreferences("app_prefs", Context.MODE_PRIVATE)
            .getBoolean("terms_agreed", false)
    }
}

@Composable
private fun SplashScreenContent() {
    val context = LocalContext.current
    val activity = LocalActivity.current
    val sharedPrefs = remember {
        context.getSharedPreferences("app_prefs", Context.MODE_PRIVATE)
    }
    var showDialog by remember { mutableStateOf(!sharedPrefs.getBoolean("terms_agreed", false)) }

    if (showDialog) {
        TermsDialog(
            onAccept = {
                sharedPrefs.edit { putBoolean("terms_agreed", true) }
                showDialog = false
                navigateToHome(context)
            },
            onDecline = {
                activity?.finish()
            },
            onTermsClick = {
                openUrl(context, "https://www.geetest.com/Service")
            },
            onPrivacyClick = {
                openUrl(context, "https://www.geetest.com/Private")
            },
        )
    } else {
        // User already agreed, navigate to home
        LaunchedEffect(Unit) {
            navigateToHome(context)
        }
    }
}

@Composable
private fun TermsDialog(
    onAccept: () -> Unit,
    onDecline: () -> Unit,
    onTermsClick: () -> Unit,
    onPrivacyClick: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = { /* Prevent dismissal */ },
        title = {
            Text("隐私条款及用户协议")
        },
        text = {
            Column {
                Text("请同意以下隐私条款及服务协议再继续使用本应用")

                Spacer(modifier = Modifier.height(16.dp))

                Row {
                    TextButton(onClick = onTermsClick) {
                        Text("服务协议")
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    TextButton(onClick = onPrivacyClick) {
                        Text("隐私条款")
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onAccept) {
                Text("接受")
            }
        },
        dismissButton = {
            TextButton(onClick = onDecline) {
                Text("拒绝")
            }
        },
    )
}

private fun navigateToHome(context: Context) {
    val intent = Intent(context, MainActivity::class.java)
    context.startActivity(intent)
}

private fun openUrl(context: Context, url: String) {
    val intent = Intent(Intent.ACTION_VIEW, url.toUri())
    context.startActivity(intent)
}
