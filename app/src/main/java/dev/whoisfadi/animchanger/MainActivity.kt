package dev.whoisfadi.animchanger

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.launch

data class RootResult(val granted: Boolean, val output: String)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { MaterialTheme(colorScheme = darkColorScheme()) { AnimChangerScreen() } }
    }
}

private suspend fun runRoot(command: String): RootResult = withContext(Dispatchers.IO) {
    try {
        val process = ProcessBuilder("su", "-c", command).redirectErrorStream(true).start()
        val output = process.inputStream.bufferedReader().readText()
        val code = process.waitFor()
        RootResult(code == 0, output.ifBlank { "Command completed (exit $code)." })
    } catch (e: Exception) {
        RootResult(false, e.message ?: "Unable to start root shell.")
    }
}

@Composable
fun AnimChangerScreen() {
    val scope = rememberCoroutineScope()
    var rootStatus by remember { mutableStateOf("Not checked") }
    var rootGranted by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("Grant root access to check device compatibility.") }
    var selected by remember { mutableStateOf("iOS 17-inspired") }

    val profiles = listOf(
        "iOS 16-inspired" to "0.85",
        "iOS 17-inspired" to "0.75",
        "iOS 18-inspired" to "0.70",
        "Pixel Smooth" to "0.80",
        "Fast & Snappy" to "0.50",
        "Balanced" to "1.00"
    )

    suspend fun checkRoot() {
        busy = true
        val result = runRoot("id")
        rootGranted = result.granted && result.output.contains("uid=0")
        rootStatus = if (rootGranted) "Root access granted" else "Root unavailable / denied"
        message = if (rootGranted) "Root shell verified. Live animation-scale controls are available." else result.output
        busy = false
    }

    suspend fun applyScales(scale: String) {
        busy = true
        val script = listOf(
            "settings put global window_animation_scale $scale",
            "settings put global transition_animation_scale $scale",
            "settings put global animator_duration_scale $scale",
            "settings get global window_animation_scale"
        ).joinToString("\n")
        val result = runRoot(script)
        message = if (result.granted) "Applied scale $scale. This changes animation duration, not the actual OEM animation artwork or curve. Reboot is normally not required." else "Apply failed: ${result.output}"
        busy = false
    }

    suspend fun resetScales() {
        busy = true
        val script = listOf(
            "settings put global window_animation_scale 1.0",
            "settings put global transition_animation_scale 1.0",
            "settings put global animator_duration_scale 1.0"
        ).joinToString("\n")
        val result = runRoot(script)
        message = if (result.granted) "Animation scales reset to Android defaults (1.0). OEM-specific animation styles are not modified." else "Reset failed: ${result.output}"
        busy = false
    }

    Scaffold { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text("AnimChanger", style = MaterialTheme.typography.headlineLarge)
            Text("Root-powered animation controls • @whoisfadi", color = MaterialTheme.colorScheme.onSurfaceVariant)
            Card {
                Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("ROOT ACCESS", style = MaterialTheme.typography.labelLarge)
                    Text(rootStatus, style = MaterialTheme.typography.titleMedium)
                    Text("Device: ${android.os.Build.MANUFACTURER} ${android.os.Build.MODEL}")
                    Text("Android: ${android.os.Build.VERSION.RELEASE} (API ${android.os.Build.VERSION.SDK_INT})")
                    Button(onClick = { scope.launch { checkRoot() } }, enabled = !busy) {
                        Text("Check / Request Root")
                    }
                }
            }
            Text("ANIMATION PROFILES", style = MaterialTheme.typography.titleMedium)
            Text("These presets adjust Android's three global animation-duration scales. They do not install genuine iOS or OEM framework transitions.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            profiles.forEach { (name, scale) ->
                Card(onClick = { selected = name }) {
                    Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(selected == name, onClick = { selected = name })
                        Column(Modifier.weight(1f)) {
                            Text(name, style = MaterialTheme.typography.titleSmall)
                            Text("Duration scale: ${scale}×", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
            Button(
                onClick = { scope.launch {
                    if (!rootGranted) message = "Check and grant root first."
                    else applyScales(profiles.firstOrNull { it.first == selected }?.second ?: "0.75")
                } },
                enabled = !busy,
                modifier = Modifier.fillMaxWidth()
            ) { Text(if (busy) "Working…" else "Apply selected profile") }
            OutlinedButton(
                onClick = { scope.launch { if (!rootGranted) message = "Check and grant root first." else resetScales() } },
                enabled = !busy,
                modifier = Modifier.fillMaxWidth()
            ) { Text("Reset to Android defaults") }
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("STATUS / LOG", style = MaterialTheme.typography.labelLarge)
                    Text(message)
                }
            }
            Text("Safety: this starter does not modify framework files, overlays, SystemUI, or OEM resources. Back up original values before experimenting.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
