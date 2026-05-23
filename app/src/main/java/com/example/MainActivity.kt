package com.example

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.testTag
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.theme.MyApplicationTheme
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.isGranted
import com.google.accompanist.permissions.rememberPermissionState

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                TranslatorApp()
            }
        }
    }
}

@OptIn(ExperimentalPermissionsApi::class, ExperimentalMaterial3Api::class)
@Composable
fun TranslatorApp(viewModel: MainViewModel = viewModel()) {
    val sourceText by viewModel.sourceText.collectAsState()
    val targetText by viewModel.targetText.collectAsState()
    val sourceLang by viewModel.sourceLang.collectAsState()
    val targetLang by viewModel.targetLang.collectAsState()
    val isTranslating by viewModel.isTranslating.collectAsState()
    val downloadState by viewModel.downloadState.collectAsState()

    var showCamera by remember { mutableStateOf(false) }
    var languagePickerType by remember { mutableStateOf<String?>(null) } 
    val cameraPermissionState = rememberPermissionState(Manifest.permission.CAMERA)
    val context = LocalContext.current

    if (showCamera) {
        if (cameraPermissionState.status.isGranted) {
            CameraScreen(
                onTextExtracted = { text ->
                    viewModel.updateSourceText(text)
                    showCamera = false
                },
                onClose = { showCamera = false }
            )
        } else {
            LaunchedEffect(Unit) {
                cameraPermissionState.launchPermissionRequest()
            }
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Camera permission required.")
                    Spacer(Modifier.height(8.dp))
                    Button(onClick = { cameraPermissionState.launchPermissionRequest() }) {
                        Text("Grant Permission")
                    }
                    Spacer(Modifier.height(8.dp))
                    TextButton(onClick = { showCamera = false }) {
                        Text("Cancel")
                    }
                }
            }
        }
        return
    }

    if (languagePickerType != null) {
        ModalBottomSheet(
            onDismissRequest = { languagePickerType = null },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            LazyColumn(modifier = Modifier.padding(16.dp)) {
                item {
                    Text(
                        text = "Select Language",
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.padding(bottom = 16.dp)
                    )
                }
                items(viewModel.allLanguages) { lang ->
                    val isDownloaded = downloadState[lang.code] == true
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                if (languagePickerType == "source") {
                                    viewModel.setSourceLang(lang)
                                } else {
                                    viewModel.setTargetLang(lang)
                                }
                                languagePickerType = null
                            }
                            .padding(vertical = 12.dp, horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(text = lang.name, fontSize = 18.sp)
                        if (isDownloaded) {
                            Icon(Icons.Default.CheckCircle, contentDescription = "Downloaded", tint = Color(0xFF4CAF50))
                        } else {
                            Icon(Icons.Default.CloudDownload, contentDescription = "Needs Download", tint = Color.Gray)
                        }
                    }
                    HorizontalDivider()
                }
            }
        }
    }

    Scaffold { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Language Selection Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                LanguageButton(lang = sourceLang, onClick = { languagePickerType = "source" })
                IconButton(onClick = { viewModel.swapLanguages() }) {
                    Icon(Icons.Default.SwapHoriz, contentDescription = "Swap Languages")
                }
                LanguageButton(lang = targetLang, onClick = { languagePickerType = "target" })
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Source Input Card
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Column(Modifier.fillMaxSize()) {
                    TextField(
                        value = sourceText,
                        onValueChange = { viewModel.updateSourceText(it) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .testTag("source_input"),
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = Color.Transparent,
                            unfocusedContainerColor = Color.Transparent,
                            focusedIndicatorColor = Color.Transparent,
                            unfocusedIndicatorColor = Color.Transparent
                        ),
                        placeholder = { Text("Enter text to translate...") }
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row {
                            IconButton(onClick = { viewModel.speakSource() }) {
                                Icon(Icons.Default.VolumeUp, contentDescription = "Speak Source")
                            }
                            IconButton(onClick = { viewModel.updateSourceText("") }) {
                                Icon(Icons.Default.Clear, contentDescription = "Clear text")
                            }
                        }
                        IconButton(onClick = { showCamera = true }) {
                            Icon(Icons.Default.CameraAlt, contentDescription = "OCR Camera")
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Target Output Card
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
            ) {
                Column(Modifier.fillMaxSize()) {
                    Box(modifier = Modifier.weight(1f).padding(16.dp)) {
                        if (isTranslating) {
                            CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                        } else {
                            Text(
                                text = targetText,
                                style = MaterialTheme.typography.bodyLarge.copy(fontSize = 20.sp),
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(8.dp),
                        horizontalArrangement = Arrangement.End
                    ) {
                        IconButton(onClick = { viewModel.speakTarget() }) {
                            Icon(Icons.Default.VolumeUp, contentDescription = "Speak Target")
                        }
                        IconButton(onClick = {
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            val clip = ClipData.newPlainText("translation", targetText)
                            clipboard.setPrimaryClip(clip)
                            Toast.makeText(context, "Copied to clipboard", Toast.LENGTH_SHORT).show()
                        }) {
                            Icon(Icons.Default.ContentCopy, contentDescription = "Copy text")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun LanguageButton(lang: LanguageItem, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        color = MaterialTheme.colorScheme.primaryContainer,
        shape = RoundedCornerShape(50),
        modifier = Modifier.height(48.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(text = lang.name, fontWeight = FontWeight.SemiBold)
            Icon(Icons.Default.ArrowDropDown, contentDescription = null)
        }
    }
}
