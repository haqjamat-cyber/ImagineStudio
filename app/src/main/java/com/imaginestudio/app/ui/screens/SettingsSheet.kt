package com.imaginestudio.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.imaginestudio.app.model.AppSettings
import com.imaginestudio.app.ui.theme.StudioPalette

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsBottomSheet(
    settings: AppSettings,
    onDismiss: () -> Unit,
    onSave: (cfUrl: String, cfSecret: String, kaggleUrl: String) -> Unit,
    onTestUrl: (String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var cfUrl by remember(settings) { mutableStateOf(settings.cloudflareWorkerUrl) }
    var cfSecret by remember(settings) { mutableStateOf(settings.cloudflareAppSecret) }
    var kaggleUrl by remember(settings) { mutableStateOf(settings.kaggleTunnelUrl) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Connect Free AI Backend",
                style = MaterialTheme.typography.headlineSmall
            )
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.secondaryContainer,
                border = BorderStroke(1.dp, StudioPalette.GoldMain.copy(alpha = 0.35f))
            ) {
                Text(
                    text = "Apna free Cloudflare Worker URL ya Kaggle Quick Tunnel URL paste karke Save karein. URL save hote hi top pill green 'Connected' ho jayega.",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.padding(12.dp)
                )
            }

            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "ENGINE A • CLOUDFLARE WORKERS AI",
                style = MaterialTheme.typography.titleSmall,
                color = StudioPalette.GoldMain
            )
            OutlinedTextField(
                value = cfUrl,
                onValueChange = { cfUrl = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Worker URL") },
                placeholder = { Text("https://my-ai-studio.username.workers.dev") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp)
            )
            OutlinedTextField(
                value = cfSecret,
                onValueChange = { cfSecret = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("App Secret (X-App-Secret)") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp)
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))

            Text(
                text = "ENGINE B • KAGGLE FREE GPU (4K UPSCALE)",
                style = MaterialTheme.typography.titleSmall,
                color = StudioPalette.GoldMain
            )
            OutlinedTextField(
                value = kaggleUrl,
                onValueChange = { kaggleUrl = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Cloudflare Quick Tunnel URL") },
                placeholder = { Text("https://random-words.trycloudflare.com") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp)
            )

            Spacer(modifier = Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        val urlToTest = if (cfUrl.isNotBlank()) cfUrl else kaggleUrl
                        onTestUrl(urlToTest)
                    },
                    modifier = Modifier.weight(1f).height(48.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("Test URL")
                }
                Button(
                    onClick = {
                        onSave(cfUrl, cfSecret, kaggleUrl)
                        onDismiss()
                    },
                    modifier = Modifier.weight(1f).height(48.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = StudioPalette.GoldMain,
                        contentColor = Color(0xFF140E02)
                    )
                ) {
                    Text("Save & Connect", fontWeight = FontWeight.Bold)
                }
            }

            Spacer(modifier = Modifier.height(28.dp))
        }
    }
}
