package com.example.trufitrack

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import com.example.trufitrack.ui.navigation.TrufiNavGraph
import com.example.trufitrack.ui.theme.TrufiTrackTheme
import org.osmdroid.config.Configuration

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Inicializar osmdroid (OpenStreetMap - sin costo, sin API key)
        Configuration.getInstance().apply {
            load(applicationContext, getSharedPreferences("osmdroid", MODE_PRIVATE))
            userAgentValue = packageName
            // Usar caché interno — no requiere permiso WRITE_EXTERNAL_STORAGE
            osmdroidBasePath = cacheDir
        }

        enableEdgeToEdge()
        setContent {
            TrufiTrackTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    TrufiNavGraph()
                }
            }
        }
    }
}
