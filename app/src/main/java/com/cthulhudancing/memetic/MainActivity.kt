package com.cthulhudancing.memetic

import android.os.Bundle
import androidx.compose.runtime.produceState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val status = produceState(initialValue = getString(R.string.checking)) {
                val app = applicationContext
                value = try {
                    val version = withContext(Dispatchers.IO) { checkEngine(app) }
                    getString(R.string.passed, version)
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (error: Exception) {
                    getString(R.string.failed, error.javaClass.simpleName)
                }
            }
            MaterialTheme(colorScheme = darkColorScheme(
                background = Color(0xFF10191D),
                primary = Color(0xFF72E6BD)
            )) {
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    Column(
                        modifier = Modifier.safeDrawingPadding().verticalScroll(rememberScrollState())
                            .padding(32.dp),
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(stringResource(R.string.app_name), style = MaterialTheme.typography.displayMedium)
                        Spacer(Modifier.height(24.dp))
                        Text(status.value, color = MaterialTheme.colorScheme.primary,
                            style = MaterialTheme.typography.titleLarge)
                        Spacer(Modifier.height(8.dp))
                        Text(stringResource(R.string.description))
                    }
                }
            }
        }
    }
}
