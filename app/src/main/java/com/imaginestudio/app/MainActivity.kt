package com.imaginestudio.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.imaginestudio.app.model.EngineType
import com.imaginestudio.app.ui.components.StudioBrandMark
import com.imaginestudio.app.ui.components.StudioIconButton
import com.imaginestudio.app.ui.screens.CreateScreen
import com.imaginestudio.app.ui.screens.GalleryScreen
import com.imaginestudio.app.ui.screens.SettingsBottomSheet
import com.imaginestudio.app.ui.theme.ImagineStudioTheme
import com.imaginestudio.app.ui.theme.StudioPalette
import com.imaginestudio.app.viewmodel.StudioViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val studioViewModel: StudioViewModel = viewModel()
            ImagineStudioApp(viewModel = studioViewModel)
        }
    }
}

@Composable
fun ImagineStudioApp(viewModel: StudioViewModel) {
    val state by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    var selectedTab by remember { mutableIntStateOf(0) }
    var showSettings by remember { mutableStateOf(false) }

    val needsSetup = when (state.settings.activeEngine) {
        EngineType.CLOUDFLARE -> state.settings.cloudflareWorkerUrl.isBlank()
        EngineType.KAGGLE -> state.settings.kaggleTunnelUrl.isBlank()
    }

    LaunchedEffect(state.statusMessage, state.errorMessage) {
        val msg = state.errorMessage ?: state.statusMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearMessages()
        }
    }

    ImagineStudioTheme(darkTheme = state.settings.isDarkTheme) {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = {
                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier.padding(bottom = 84.dp)
                )
            }
        ) { _ ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                ) {
                    // Custom Luxury Top Header
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            StudioBrandMark(size = 38.dp)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = "ImagineStudio",
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                                Text(
                                    text = "AI ARTWORK STUDIO",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = StudioPalette.GoldMain
                                )
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            StudioIconButton(onClick = { viewModel.toggleTheme() }) {
                                Icon(
                                    imageVector = if (state.settings.isDarkTheme) {
                                        Icons.Rounded.LightMode
                                    } else {
                                        Icons.Rounded.DarkMode
                                    },
                                    contentDescription = "Toggle Theme",
                                    modifier = Modifier.size(19.dp),
                                    tint = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            StudioIconButton(
                                onClick = { showSettings = true },
                                showBadgeDot = needsSetup
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Settings,
                                    contentDescription = "Settings",
                                    modifier = Modifier.size(19.dp),
                                    tint = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }

                    // Active Tab Screen
                    Box(modifier = Modifier.weight(1f)) {
                        if (selectedTab == 0) {
                            CreateScreen(
                                state = state,
                                viewModel = viewModel,
                                onOpenSettings = { showSettings = true },
                                onShare = { item ->
                                    val intent = viewModel.createShareIntent(item)
                                    context.startActivity(
                                        android.content.Intent.createChooser(intent, "Share Artwork")
                                    )
                                }
                            )
                        } else {
                            GalleryScreen(
                                history = state.history,
                                onSaveToPhone = { viewModel.exportToGallery(it) },
                                onShare = { item ->
                                    val intent = viewModel.createShareIntent(item)
                                    context.startActivity(
                                        android.content.Intent.createChooser(intent, "Share Artwork")
                                    )
                                },
                                onDelete = { viewModel.deleteItem(it) },
                                onReusePrompt = {
                                    viewModel.reusePromptFromHistory(it)
                                    selectedTab = 0
                                }
                            )
                        }
                    }
                }

                // Floating Glassmorphic Pill Bottom Dock
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(horizontal = 28.dp, vertical = 14.dp)
                ) {
                    Surface(
                        modifier = Modifier
                            .shadow(
                                elevation = 18.dp,
                                shape = RoundedCornerShape(999.dp),
                                ambientColor = Color.Black.copy(alpha = 0.25f),
                                spotColor = Color.Black.copy(alpha = 0.25f)
                            ),
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Row(
                            modifier = Modifier.padding(6.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            FloatingDockItem(
                                selected = selectedTab == 0,
                                icon = Icons.Rounded.AutoAwesome,
                                label = "Create",
                                onClick = { selectedTab = 0 }
                            )
                            FloatingDockItem(
                                selected = selectedTab == 1,
                                icon = Icons.Rounded.PhotoLibrary,
                                label = if (state.history.isEmpty()) "Gallery" else "Gallery (${state.history.size})",
                                onClick = { selectedTab = 1 }
                            )
                        }
                    }
                }
            }
        }

        if (showSettings) {
            SettingsBottomSheet(
                settings = state.settings,
                onDismiss = { showSettings = false },
                onSave = { cfUrl, cfSecret, kaggleUrl ->
                    viewModel.saveConnectionSettings(cfUrl, cfSecret, kaggleUrl)
                },
                onTestUrl = { url -> viewModel.testConnection(url) }
            )
        }
    }
}

@Composable
private fun FloatingDockItem(
    selected: Boolean,
    icon: ImageVector,
    label: String,
    onClick: () -> Unit
) {
    val bgColor by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
        label = "dockBg"
    )
    val contentColor by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
        label = "dockFg"
    )

    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(bgColor)
            .clickable { onClick() }
            .padding(horizontal = 22.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            modifier = Modifier.size(18.dp),
            tint = if (selected) StudioPalette.GoldMain else contentColor
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = contentColor
        )
    }
}
