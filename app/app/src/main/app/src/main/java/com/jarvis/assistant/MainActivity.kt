package com.jarvis.assistant

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import java.util.Locale

private val Cyan = Color(0xFF00E5FF)
private val Dark = Color(0xFF061321)

class MainActivity : ComponentActivity() {

    private var tts: TextToSpeech? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        tts = TextToSpeech(this) { status ->
            if (status == TextToSpeech.SUCCESS) {
                tts?.language = Locale("en", "IN")
            }
        }

        setContent {
            JarvisScreen(
                onSpeak = { message, lang ->
                    tts?.language = if (lang == "hi")
                        Locale("hi", "IN")
                    else
                        Locale("en", "IN")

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

    override fun onDestroy() {
        tts?.shutdown()
        super.onDestroy()
    }
}

@Composable
fun JarvisScreen(onSpeak: (String, String) -> Unit) {

    var language by remember { mutableStateOf("en") }
    var heard by remember { mutableStateOf("Waiting for your command...") }
    var reply by remember { mutableStateOf("Good day. JARVIS systems are ready.") }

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

                reply = if (language == "hi")
                    "Aapne kaha: $phrase"
                else
                    "You said: $phrase"

                onSpeak(reply, language)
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
                    listOf(
                        Color(0xFF102D45),
                        Dark,
                        Color.Black
                    )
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
                "J",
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

                Text("JARVIS", color = Cyan)
                Spacer(Modifier.height(8.dp))
                Text(reply, color = Color.White)
            }
        }

        Spacer(Modifier.height(25.dp))

        Button(
            onClick = {
                val granted = ContextCompat.checkSelfPermission(
                    androidx.compose.ui.platform.LocalContext.current,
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
                "🎙  TAP TO SPEAK",
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(Modifier.weight(1f))

        Text(
            "JARVIS • ANDROID STARTER",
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
