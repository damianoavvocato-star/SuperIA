package it.superiaprivata.app.chat

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

@Composable
fun OpenRouterConnectionPanel(callbackStatus: String? = null) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val connection = remember(context) { runCatching { OnlineConnectionStore(context).load() } }
    val config = connection.getOrNull()
    var connected by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var status by remember {
        mutableStateOf(
            connection.exceptionOrNull()?.message
                ?: if (config?.isConfigured == true) "Controllo collegamento OpenRouter…" 
                else "Prima associa il dispositivo al backend SuperIA."
        )
    }

    suspend fun refreshStatus() {
        if (config?.isConfigured != true) {
            connected = false
            status = "Associa prima il dispositivo al backend SuperIA."
            return
        }
        try {
            val result = OnlineAssistantClient.openRouterLinkStatus(config)
            connected = result.connected
            status = if (connected) {
                "OpenRouter collegato. SuperIA userà esclusivamente modelli gratuiti verificati."
            } else {
                "OpenRouter non è collegato. Puoi continuare a usare gli altri provider gratuiti configurati."
            }
        } catch (error: Exception) {
            status = error.message ?: "Impossibile verificare il collegamento."
        }
    }

    LaunchedEffect(config?.endpoint, config?.deviceId, callbackStatus) {
        if (callbackStatus == "connected") {
            status = "Autorizzazione completata: verifico il collegamento…"
        } else if (callbackStatus == "cancelled" || callbackStatus == "failed" || callbackStatus == "error" || callbackStatus == "denied") {
            status = if (callbackStatus == "cancelled" || callbackStatus == "denied") "Hai annullato il collegamento. Puoi riprovare quando vuoi." else "Il collegamento non è riuscito. Puoi riprovare quando vuoi."
        }
        refreshStatus()
    }

    ElevatedCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("Provider AI gratuiti", style = MaterialTheme.typography.titleLarge)
            Text(
                "Collega facoltativamente il tuo account OpenRouter tramite la pagina ufficiale. La password non viene inserita né salvata in SuperIA."
            )
            Text(
                "SuperIA seleziona solo modelli con prezzo esplicitamente pari a zero. Non userà crediti, modelli a pagamento o fallback a pagamento.",
                style = MaterialTheme.typography.bodySmall
            )
            Text(
                if (connected) "Stato: collegato" else "Stato: non collegato",
                style = MaterialTheme.typography.titleMedium,
                color = if (connected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
            )
            Text(status, style = MaterialTheme.typography.bodySmall)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    enabled = !busy && config?.isConfigured == true && !connected,
                    onClick = {
                        scope.launch {
                            busy = true
                            try {
                                val start = OnlineAssistantClient.startOpenRouterLink(config!!)
                                context.startActivity(
                                    Intent(Intent.ACTION_VIEW, Uri.parse(start.authorizationUrl))
                                )
                                status = "Completa l'autorizzazione sulla pagina ufficiale OpenRouter. Poi tornerai automaticamente a SuperIA."
                            } catch (error: Exception) {
                                status = error.message ?: "Impossibile avviare il collegamento."
                            } finally {
                                busy = false
                            }
                        }
                    }
                ) { Text(if (busy) "Attendi…" else "Collega OpenRouter") }
                OutlinedButton(
                    enabled = !busy && connected && config?.isConfigured == true,
                    onClick = {
                        scope.launch {
                            busy = true
                            try {
                                OnlineAssistantClient.disconnectOpenRouter(config!!)
                                connected = false
                                status = "OpenRouter scollegato da questo dispositivo."
                            } catch (error: Exception) {
                                status = error.message ?: "Disconnessione non riuscita."
                            } finally {
                                busy = false
                            }
                        }
                    }
                ) { Text("Scollega") }
            }
            OutlinedButton(
                enabled = !busy && config?.isConfigured == true,
                onClick = {
                    scope.launch {
                        busy = true
                        refreshStatus()
                        busy = false
                    }
                }
            ) { Text("Aggiorna stato") }
        }
    }
}
