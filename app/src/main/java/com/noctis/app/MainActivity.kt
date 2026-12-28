package com.noctis.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

private val Night = Color(0xFF09080D)
private val Panel = Color(0xFF19151F)
private val Violet = Color(0xFF9B70C9)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { NoctisApp() }
    }
}

@Composable
private fun NoctisApp() {
    var message by remember { mutableStateOf("") }
    var context by remember { mutableStateOf("") }
    var answer by remember { mutableStateOf("") }
    var tone by remember { mutableStateOf("Natural") }
    var useAi by remember { mutableStateOf(true) }
    var loading by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("Modo local disponible") }
    val tones = listOf("Natural", "Coqueto", "Seco", "Gracioso", "Romántico", "Sarcástico")
    MaterialTheme(colorScheme = darkColorScheme(background = Night, surface = Panel, primary = Violet)) {
        Column(Modifier.fillMaxSize().background(Night).verticalScroll(rememberScrollState()).padding(22.dp)) {
            Text("NOCTIS", color = Color(0xFFECE6F2), fontSize = 34.sp, fontWeight = FontWeight.Black)
            Text("conversaciones desde la penumbra", color = Violet, fontSize = 13.sp)
            Spacer(Modifier.height(24.dp))
            Text("¿QUÉ TE DIJERON?", color = Violet, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            OutlinedTextField(message, { message = it }, Modifier.fillMaxWidth().heightIn(min = 120.dp), placeholder = { Text("Pega aquí el mensaje...") })
            Spacer(Modifier.height(14.dp))
            Text("CONTEXTO (OPCIONAL)", color = Violet, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            OutlinedTextField(context, { context = it }, Modifier.fillMaxWidth(), placeholder = { Text("¿Qué está pasando?") })
            Spacer(Modifier.height(14.dp))
            Text("TONO", color = Violet, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            Column {
                tones.chunked(3).forEach { group ->
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        group.forEach { item -> FilterChip(selected = tone == item, onClick = { tone = item }, label = { Text(item) }) }
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                Switch(checked = useAi, onCheckedChange = { useAi = it })
                Spacer(Modifier.width(8.dp))
                Text("Intentar IA online", color = Color(0xFFECE6F2))
            }
            Text(status, color = Color.Gray, fontSize = 11.sp)
            Spacer(Modifier.height(16.dp))
            Button(
                enabled = !loading,
                onClick = {
                    if (message.isBlank()) {
                        answer = "Primero pega el mensaje que quieres responder."
                    } else if (useAi && BuildConfig.NOCTIS_API_URL.isNotBlank()) {
                        loading = true
                        status = "Conectando con Noctis IA…"
                        val activity = androidx.compose.ui.platform.LocalContext.current as? ComponentActivity
                        Thread {
                            val result = requestAi(message, context, tone)
                            activity?.runOnUiThread {
                                answer = result ?: makeReply(message, context, tone)
                                status = if (result == null) "IA no disponible; se usó el modo local." else "Respuesta generada por IA."
                                loading = false
                            }
                        }.start()
                    } else {
                        answer = makeReply(message, context, tone)
                        status = if (useAi) "Falta configurar el servidor; se usó el modo local." else "Modo local activo."
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp)
            ) { Text(if (loading) "CONECTANDO…" else "GENERAR RESPUESTA") }
            if (answer.isNotBlank()) {
                Spacer(Modifier.height(20.dp))
                Text("PROPUESTA", color = Violet, fontWeight = FontWeight.Bold)
                Surface(color = Panel, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                    Text(answer, Modifier.padding(16.dp), color = Color(0xFFECE6F2))
                }
            }
            Spacer(Modifier.height(26.dp))
            Text("Noctis sugiere; tú decides. Habla con autenticidad y respeto.", color = Color.Gray, fontSize = 11.sp)
        }
    }
}

private fun requestAi(message: String, context: String, tone: String): String? {
    if (BuildConfig.NOCTIS_API_URL.isBlank()) return null
    return try {
        val connection = (URL(BuildConfig.NOCTIS_API_URL.trimEnd('/') + "/api/reply").openConnection() as HttpURLConnection)
        connection.requestMethod = "POST"
        connection.connectTimeout = 12000
        connection.readTimeout = 25000
        connection.doOutput = true
        connection.setRequestProperty("Content-Type", "application/json")
        val body = JSONObject().put("message", message).put("context", context).put("tone", tone).toString()
        connection.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
        if (connection.responseCode !in 200..299) return null
        val response = connection.inputStream.bufferedReader().use { it.readText() }
        connection.disconnect()
        JSONObject(response).optString("reply").takeIf { it.isNotBlank() }
    } catch (_: Exception) { null }
}

private fun makeReply(message: String, context: String, tone: String): String {
    if (message.isBlank()) return "Primero pega el mensaje que quieres responder."
    val lower = message.lowercase()
    val base = when {
        lower.contains("perdón") || lower.contains("lo siento") -> "Gracias por decírmelo. Me importa entender qué pasó y hablarlo con calma."
        lower.contains("jaja") -> "JAJA, no esperaba esa respuesta. ¿Y ahora qué sigue?"
        lower.contains("?") -> "Buena pregunta. Quiero responderte bien, ¿me das un segundo para pensarlo?"
        else -> "Te leo. Me interesa lo que dices; cuéntame un poco más."
    }
    return when (tone) {
        "Seco" -> "Entiendo. Gracias por decirlo."
        "Gracioso" -> "JAJA, esa no me la esperaba. $base"
        "Coqueto" -> "No voy a mentir, me sacaste una sonrisa. $base"
        "Romántico" -> "Me gusta poder hablar contigo con sinceridad. $base"
        "Sarcástico" -> "Vaya giro de acontecimientos. $base"
        else -> if (context.isNotBlank()) "$base\n\nContexto considerado: $context" else base
    }
}
