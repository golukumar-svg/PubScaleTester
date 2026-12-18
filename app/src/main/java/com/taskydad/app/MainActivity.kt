package com.taskydad.app

import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.pubscale.sdkone.offerwall.OfferWall
import com.pubscale.sdkone.offerwall.OfferWallConfig
import com.pubscale.sdkone.offerwall.models.OfferWallListener
import com.pubscale.sdkone.offerwall.models.Reward
import com.pubscale.sdkone.offerwall.models.OfferWallInitListener
import com.pubscale.sdkone.offerwall.models.errors.InitError

private const val TAG = "PubScaleTester"
private const val DEFAULT_APP_ID = "23066415"

class MainActivity : ComponentActivity() {
    private var initialized = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                TesterScreen(
                    onLaunch = { appId, uniqueId, sandbox, status ->
                        initializeAndLaunch(appId, uniqueId, sandbox, status)
                    }
                )
            }
        }
    }

    private fun initializeAndLaunch(
        appId: String,
        uniqueId: String,
        sandbox: Boolean,
        status: (String) -> Unit
    ) {
        if (appId.isBlank() || uniqueId.isBlank()) {
            status("App ID aur Unique ID dono bharein.")
            return
        }

        status("PubScale SDK initialize ho raha hai...")
        if (initialized) {
            try { OfferWall.destroy() } catch (e: Exception) {
                Log.w(TAG, "Destroy before re-init failed", e)
            }
            initialized = false
        }

        val config = OfferWallConfig.Builder(this, appId.trim())
            .setUniqueId(uniqueId.trim())
            .setSandboxEnabled(sandbox)
            .setFullscreenEnabled(true)
            .build()

        OfferWall.init(config, object : OfferWallInitListener {
            override fun onInitSuccess() {
                initialized = true
                runOnUiThread {
                    status("SDK ready. Offerwall launch ho raha hai...")
                    val listener = object : OfferWallListener {
                        override fun onOfferWallShowed() {
                            runOnUiThread { status("Offerwall successfully opened.") }
                            Log.d(TAG, "Offerwall showed")
                        }

                        override fun onOfferWallClosed() {
                            runOnUiThread { status("Offerwall band ho gaya.") }
                            Log.d(TAG, "Offerwall closed")
                        }

                        override fun onRewardClaimed(reward: Reward) {
                            Log.d(TAG, "Reward callback received: $reward")
                            runOnUiThread { status("Reward callback received. Details Logcat mein dekhein.") }
                        }

                        override fun onFailed(message: String) {
                            Log.e(TAG, "Offerwall failed: $message")
                            runOnUiThread { status("Offerwall error: $message") }
                        }
                    }
                    try {
                        OfferWall.launch(this@MainActivity, listener)
                    } catch (e: Exception) {
                        Log.e(TAG, "Launch failed", e)
                        status("Launch error: ${e.message ?: "unknown error"}")
                    }
                }
            }

            override fun onInitFailed(error: InitError) {
                Log.e(TAG, "Initialization failed: $error")
                runOnUiThread { status("SDK initialization failed: $error") }
            }
        })
    }
}

@Composable
private fun TesterScreen(
    onLaunch: (String, String, Boolean, (String) -> Unit) -> Unit
) {
    var appId by remember { mutableStateOf(DEFAULT_APP_ID) }
    var uniqueId by remember { mutableStateOf("pubscale_tester_user_001") }
    var sandbox by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("Ready. Offerwall kholne ke liye button dabayein.") }

    Scaffold { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(22.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text("PubScale Tester", style = MaterialTheme.typography.headlineMedium)
            Text("Original PubScale Android Offerwall SDK tester", style = MaterialTheme.typography.bodyMedium)

            OutlinedTextField(
                value = appId,
                onValueChange = { appId = it },
                label = { Text("PubScale App ID") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
            OutlinedTextField(
                value = uniqueId,
                onValueChange = { uniqueId = it },
                label = { Text("Unique User ID") },
                supportingText = { Text("Har tester user ke liye stable unique ID rakhein.") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            Card {
                Column(Modifier.padding(14.dp)) {
                    Text("Android Package ID", style = MaterialTheme.typography.labelLarge)
                    Text("com.taskydad.app", style = MaterialTheme.typography.bodyLarge)
                    Text("Ye build configuration mein fixed hai.", style = MaterialTheme.typography.bodySmall)
                }
            }

            Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                Checkbox(checked = sandbox, onCheckedChange = { sandbox = it })
                Column {
                    Text("Sandbox mode")
                    Text("Testing ke liye PubScale sandbox app ID/config use karein.", style = MaterialTheme.typography.bodySmall)
                }
            }

            Button(
                onClick = {
                    onLaunch(appId, uniqueId, sandbox) { newStatus -> status = newStatus }
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Open PubScale Offerwall")
            }

            HorizontalDivider()
            Text("Status", style = MaterialTheme.typography.titleMedium)
            Text(status, style = MaterialTheme.typography.bodyMedium)
            Text(
                "Note: Reward callback ko sirf tester status ke liye log kiya jata hai. Is sample mein koi TaskyDad wallet/backend balance credit nahi hota.",
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}
