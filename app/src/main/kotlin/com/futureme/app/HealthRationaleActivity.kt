package com.futureme.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.futureme.core.ui.components.FutureMeCard
import com.futureme.core.ui.theme.FutureMeTheme

class HealthRationaleActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            FutureMeTheme(darkTheme = true) {
                Scaffold { padding ->
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(padding)
                            .padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("Health Connect Privacy", style = MaterialTheme.typography.headlineMedium)
                        FutureMeCard {
                            Text(
                                "2028ISMINE reads steps, workout sessions, and optional sleep or heart rate solely to display your unified activity timeline and readiness locally on this device.",
                                style = MaterialTheme.typography.bodyLarge
                            )
                            Text(
                                "Data never leaves your phone, manual logging always works without Health Connect, and you can revoke access anytime.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Button(onClick = { finish() }) {
                                Text("Close")
                            }
                        }
                    }
                }
            }
        }
    }
}
