package com.jarvis.assistant

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognizerIntent
import android.speech.tts.TextToSpeech
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import java.util.concurrent.Executors

private const val JARVIS_API =
    "https://jarvis-ai-brainl.dasanthony7904.workers.dev"

private val Cyan = Color(0xFF00E5FF)
private val Dark = Color(0xFF061321)

class MainActivity : ComponentActivity() {

    private var tts: TextToSpeech? = null
    private val executor = Executors.newSingleThreadExecutor()
    private val mainHandler = Handler(Looper.getMainLooper())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        tts = TextToSpeech(this) { status ->
            if (status == TextToSpeech.SUCCESS) {
                tts?.language = Locale("en", "IN")
            }
        }

        setContent {
            JarvisScreen(
                onAsk = { message, callback ->
                    askJarvis(message, callback)
                },
                onSpeak = { message, lang ->
                    tts?.language = if (lang == "hi") {
                        Locale("hi", "IN")
                    } else {
                        Locale("en", "IN")
                    }

                    tts?.speak(
                        message,
                        TextToSpeech.QUEUE_FLUSH,
                        null,
                        "jarvis"
                    )
                }
            )
        }
    }

    private fun askJarvis(
        message: String,
        callback: (String) -> Unit
    ) {
        executor.execute {
            var answer = "Sorry, I could not connect to JARVIS AI."

            try {
                val connection =
                    URL(JARVIS_API).openConnection() as HttpURLConnection

                connection.requestMethod = "POST"
                connection.connectTimeout = 20000
                connection.readTimeout = 30000
                connection.doOutput = true
                connection.setRequestProperty(
                    "Content-Type",
                    "application/json"
                )

                val requestBody = JSONObject()
                    .put("message", message)
                    .toString()

                connection.outputStream.use {
                    it.write(requestBody.toByteArray(Charsets.UTF_8))
                }

                val status = connection.responseCode

                val stream = if (status in 200..299) {
                    connection.inputStream
                } else {
                    connection.errorStream
                }

                val response = stream.bufferedReader().use {
                    it.readText()
                }

                val result = JSONObject(response)

                answer = if (status in 200..299) {
                    result.optString("reply", "No reply received.")
                } else {
                    "AI error: " +
                        result.optString("error", "Request failed")
                }

                connection.disconnect()

            } catch (e: Exception) {
                answer = "Connection error: ${e.message}"
            }

            mainHandler.post {
                callback(answer)
            }
        }
    }

    override fun onDestroy() {
        tts?.shutdown()
        executor.shutdown()
        super.onDestroy()
    }
}

@Composable
fun JarvisScreen(
    onAsk: (String, (String) -> Unit) -> Unit,
    onSpeak: (String, String) -> Unit
) {
    val context = LocalContext.current

    var language by remember { mutableStateOf("en") }
    var heard by remember { mutableStateOf("Waiting for your command...") }
    var reply by remember {
        mutableStateOf("Good day. JARVIS AI systems are ready.")
    }
    var loading by remember { mutableStateOf(false) }

    val speechLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val words = result.data?.getStringArrayListExtra(
                RecognizerIntent.EXTRA_RESULTS
            )

            val phrase = words?.firstOrNull().orEmpty()

            if (phrase.isNotBlank()) {
                heard = phrase
                reply = "Thinking..."
                loading = true

                onAsk(phrase) { response ->
                    reply = response
                    loading = false
                    onSpeak(response, language)
                }
            }
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            launchSpeech(language, speechLauncher)
        } else {
            reply = "Microphone permission is required."
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF102D45), Dark, Color.Black)
                )
            )
            .padding(22.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(35.dp))

        Text(
            "J.A.R.V.I.S",
            color = Cyan,
            fontSize = 32.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 5.sp
        )

        Text(
            "PERSONAL AI ASSISTANT",
            color = Color.LightGray,
            fontSize = 11.sp,
            letterSpacing = 3.sp
        )

        Spacer(Modifier.height(45.dp))

        Box(
            modifier = Modifier
                .size(205.dp)
                .background(
                    Brush.radialGradient(
                        listOf(Cyan, Color(0xFF123B55), Dark)
                    ),
                    CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            Text(
                if (loading) "..." else "J",
                color = Color.White,
                fontSize = 105.sp,
                fontWeight = FontWeight.Light
            )
        }

        Spacer(Modifier.height(30.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            FilterChip(
                selected = language == "en",
                onClick = { language = "en" },
                label = { Text("ENGLISH") }
            )

            FilterChip(
                selected = language == "hi",
                onClick = { language = "hi" },
                label = { Text("हिन्दी") }
            )
        }

        Spacer(Modifier.height(25.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = Color(0xFF10283A)
            )
        ) {
            Column(Modifier.padding(18.dp)) {
                Text("YOU SAID", color = Cyan)
                Spacer(Modifier.height(8.dp))
                Text(heard, color = Color.White)

                Spacer(Modifier.height(18.dp))

                Text("JARVIS AI", color = Cyan)
                Spacer(Modifier.height(8.dp))
                Text(reply, color = Color.White)
            }
        }

        Spacer(Modifier.height(25.dp))

        Button(
            onClick = {
                val granted = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.RECORD_AUDIO
                ) == PackageManager.PERMISSION_GRANTED

                if (granted) {
                    launchSpeech(language, speechLauncher)
                } else {
                    permissionLauncher.launch(
                        Manifest.permission.RECORD_AUDIO
                    )
                }
            },
            enabled = !loading,
            modifier = Modifier
                .fillMaxWidth()
                .height(58.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = Cyan,
                contentColor = Dark
            ),
            shape = RoundedCornerShape(30.dp)
        ) {
            Text(
                if (loading) "THINKING..." else "🎙  TALK TO JARVIS",
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(Modifier.weight(1f))

        Text(
            "JARVIS • AI CONNECTED",
            color = Color.Gray,
            fontSize = 10.sp
        )
    }
}

private fun launchSpeech(
    language: String,
    launcher: androidx.activity.result.ActivityResultLauncher<Intent>
) {
    val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
        putExtra(
            RecognizerIntent.EXTRA_LANGUAGE_MODEL,
            RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
        )
        putExtra(
            RecognizerIntent.EXTRA_LANGUAGE,
            if (language == "hi") "hi-IN" else "en-IN"
        )
    }

    try {
        launcher.launch(intent)
    } catch (_: Exception) {
    }
}

