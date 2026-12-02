package com.example.watersort

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        val progress = Progress(applicationContext)
        setContent {
            MaterialTheme(colorScheme = darkColorScheme()) {
                AppRoot(progress)
            }
        }
    }
}

@Composable
fun AppRoot(progress: Progress) {
    var screen by remember { mutableIntStateOf(-1) } // -1 = القائمة، غير ذلك = رقم المستوى
    var unlocked by remember { mutableIntStateOf(progress.unlocked) }

    BackHandler(enabled = screen >= 0) { screen = -1 }

    Box(
        Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF1B1464), Color(0xFF0F3057), Color(0xFF00695C))
                )
            )
            .systemBarsPadding()
    ) {
        if (screen < 0) {
            MenuScreen(unlocked, progress) { screen = it }
        } else {
            key(screen) {
                GameScreen(
                    levelIndex = screen,
                    onBack = { screen = -1 },
                    onWin = { moves ->
                        progress.saveBest(screen, moves)
                        val newUnlocked = minOf(LEVELS.size, screen + 2)
                        if (newUnlocked > unlocked) {
                            unlocked = newUnlocked
                            progress.unlocked = newUnlocked
                        }
                    },
                    onNext = { screen = if (screen + 1 < LEVELS.size) screen + 1 else -1 }
                )
            }
        }
    }
}

@Composable
fun MenuScreen(unlocked: Int, progress: Progress, onPlay: (Int) -> Unit) {
    Column(
        Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text("فرز السوائل", fontSize = 38.sp, fontWeight = FontWeight.Bold, color = Color.White)
        Spacer(Modifier.height(8.dp))
        Text(
            "رتّب الألوان حتى يحتوي كل أنبوب على لون واحد",
            color = Color(0xFFB0BEC5),
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(32.dp))
        LEVELS.forEachIndexed { i, _ ->
            val open = i < unlocked
            val best = progress.best(i)
            Button(
                onClick = { onPlay(i) },
                enabled = open,
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 6.dp)
                    .height(72.dp)
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("المستوى ${i + 1} — ${LEVEL_NAMES[i]}", fontSize = 18.sp)
                    Text(
                        when {
                            !open -> "🔒 مقفل"
                            best > 0 -> "أفضل نتيجة: $best حركة"
                            else -> "لم يُلعب بعد"
                        },
                        fontSize = 12.sp
                    )
                }
            }
        }
    }
}
