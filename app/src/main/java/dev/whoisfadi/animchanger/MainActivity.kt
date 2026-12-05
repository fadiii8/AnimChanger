package dev.whoisfadi.animchanger

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val PREFIX = "dev.whoisfadi.animstyle."

private val NAMES = linkedMapOf(
    "hios17" to "HiOS 17",
    "coloros17" to "ColorOS 17",
    "coloros15" to "ColorOS 15",
    "oxygenos16" to "OxygenOS 16",
    "oneui7" to "One UI 7",
    "oneui85" to "One UI 8.5",
    "oneui9" to "One UI 9",
    "realme6" to "realme UI 6",
    "realme7" to "realme UI 7",
    "originos6" to "OriginOS 6"
)

private data class Ov(val id: String, val enabled: Boolean)

private suspend fun su(cmd: String): Pair<Boolean, String> = withContext(Dispatchers.IO) {
    try {
        val p = ProcessBuilder("su", "-c", cmd).redirectErrorStream(true).start()
        val out = p.inputStream.bufferedReader().readText()
        Pair(p.waitFor() == 0, out)
    } catch (e: Exception) {
        Pair(false, e.message ?: "")
    }
}

private fun parse(out: String): List<Ov> {
    val found = Regex("\\[(.)\\]\\s+" + Regex.escape(PREFIX) + "(\\S+)")
        .findAll(out)
        .map { Ov(it.groupValues[2], it.groupValues[1] == "x") }
        .toList()
    return NAMES.keys.mapNotNull { k -> found.firstOrNull { it.id == k } }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { MaterialTheme(colorScheme = darkColorScheme()) { Screen() } }
    }
}

@Composable
private fun Screen() {
    val scope = rememberCoroutineScope()
    var list by remember { mutableStateOf<List<Ov>>(emptyList()) }
    var rootOk by remember { mutableStateOf(true) }
    var loaded by remember { mutableStateOf(false) }
    var sel by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    var speed by remember { mutableStateOf("1.0") }

    suspend fun refresh() {
        val r = su("cmd overlay list --user 0")
        rootOk = r.first
        list = if (r.first) parse(r.second) else emptyList()
        sel = list.firstOrNull { it.enabled }?.id
        loaded = true
    }

    LaunchedEffect(Unit) { refresh() }

    Column(Modifier.fillMaxSize().systemBarsPadding().padding(20.dp)) {
        Text("AnimChanger", fontSize = 26.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(16.dp))

        if (!loaded) {
            Text("...", fontSize = 16.sp)
            Spacer(Modifier.weight(1f))
        } else if (!rootOk) {
            Text("Root access required", fontSize = 16.sp)
            Spacer(Modifier.weight(1f))
        } else if (list.isEmpty()) {
            Text("Module not installed", fontSize = 16.sp)
            Spacer(Modifier.weight(1f))
        } else {
            LazyColumn(Modifier.weight(1f)) {
                items(list, key = { it.id }) { o ->
                    Row(
                        Modifier.fillMaxWidth().clickable { sel = o.id }.padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(selected = sel == o.id, onClick = { sel = o.id })
                        Text(NAMES[o.id] ?: o.id, fontSize = 17.sp, modifier = Modifier.weight(1f))
                        if (o.enabled) Text("Active", color = Color(0xFF5BD68A), fontSize = 13.sp)
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = {
                        val s = sel ?: return@Button
                        scope.launch {
                            busy = true
                            val cmds = list.filter { it.id != s }
                                .map { "cmd overlay disable --user 0 $PREFIX${it.id}" } +
                                "cmd overlay enable --user 0 $PREFIX$s"
                            su(cmds.joinToString(" ; "))
                            refresh()
                            busy = false
                        }
                    },
                    enabled = sel != null && !busy,
                    modifier = Modifier.weight(1f)
                ) { Text("Apply") }
                OutlinedButton(
                    onClick = {
                        scope.launch {
                            busy = true
                            su(list.joinToString(" ; ") { "cmd overlay disable --user 0 $PREFIX${it.id}" })
                            refresh()
                            busy = false
                        }
                    },
                    enabled = !busy,
                    modifier = Modifier.weight(1f)
                ) { Text("Default") }
            }
        }

        Spacer(Modifier.height(18.dp))
        Text("Speed", fontSize = 15.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(6.dp))
        Row(Modifier.fillMaxWidth()) {
            listOf("0.5", "0.75", "1.0", "1.25").forEach { v ->
                OutlinedButton(
                    onClick = {
                        speed = v
                        scope.launch {
                            su(
                                "settings put global window_animation_scale $v ; " +
                                    "settings put global transition_animation_scale $v ; " +
                                    "settings put global animator_duration_scale $v"
                            )
                        }
                    },
                    modifier = Modifier.weight(1f).padding(horizontal = 2.dp)
                ) { Text(if (speed == v) "[$v]" else v, fontSize = 13.sp) }
            }
        }

        Spacer(Modifier.height(18.dp))
        Text(
            "@testicleinspector_011   |   Telegram @idk_base",
            fontSize = 12.sp,
            color = Color(0xFF9A9AA3),
            modifier = Modifier.fillMaxWidth()
        )
    }
}
