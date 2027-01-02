package it.superiaprivata.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import it.superiaprivata.app.chat.AssistantChatPanel
import it.superiaprivata.app.chat.CrashLogStore

/**
 * SuperIA opens directly in its unified chat.
 *
 * Documents, images, video and audio are selected from the chat attachment (+)
 * menu. There is intentionally no separate Functions/Dashboard screen.
 */
class MainActivity : ComponentActivity() {
    private val openRouterCallbackStatus = mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        openRouterCallbackStatus.value = callbackStatus(intent)
        CrashLogStore.install(applicationContext)

        setContent {
            MaterialTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    AssistantChatPanel(
                        openRouterCallbackStatus = openRouterCallbackStatus.value,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        openRouterCallbackStatus.value = callbackStatus(intent)
    }

    private fun callbackStatus(intent: android.content.Intent?): String? {
        val uri = intent?.data ?: return null
        if (uri.scheme != "superia" || uri.host != "oauth" || uri.path != "/openrouter") return null
        return uri.getQueryParameter("status")?.takeIf {
            it in setOf("connected", "cancelled", "failed")
        }
    }
}
