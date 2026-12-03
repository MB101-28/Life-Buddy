package com.example.ui

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import com.example.audio.VoiceRecorderHelper
import com.example.data.ConnectivityStatus
import com.example.ui.theme.LocalWellnessPalette
import com.example.viewmodel.ArtworkStudioUiState
import com.example.viewmodel.AudioTranscribeTarget
import com.example.viewmodel.AudioTranscribeUiState
import com.example.viewmodel.DocHelperUiState
import com.example.viewmodel.DocTaskPreset
import com.example.viewmodel.GroundingSource
import java.io.File

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeworkAndArtStudioSection(
    childName: String,
    connectivityStatus: ConnectivityStatus,
    artworkStudioState: ArtworkStudioUiState,
    docHelperState: DocHelperUiState,
    audioTranscribeState: AudioTranscribeUiState,
    onGenerateOrEditArtwork: (sourceUri: Uri?, prompt: String, isEditMode: Boolean) -> Unit,
    onResetArtworkStudio: () -> Unit,
    onShareArtwork: (String) -> Unit,
    onApplyArtworkAsMascot: (String) -> Unit,
    onAnalyzeDocument: (
        uri: Uri?,
        mimeType: String,
        fileName: String,
        prompt: String,
        useLiveSearch: Boolean
    ) -> Unit,
    onResetDocHelper: () -> Unit,
    onSpeakReply: (String) -> Unit,
    onTranscribeAudio: (filePath: String, target: AudioTranscribeTarget) -> Unit,
    onResetAudioTranscribe: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val palette = LocalWellnessPalette.current

    // Artwork studio local state
    var isEditMode by remember { mutableStateOf(false) }
    var artPrompt by remember { mutableStateOf("") }
    var pickedArtUri by remember { mutableStateOf<Uri?>(null) }

    // Homework / PDF helper local state
    var pickedDocUri by remember { mutableStateOf<Uri?>(null) }
    var pickedDocMime by remember { mutableStateOf("") }
    var pickedDocName by remember { mutableStateOf("") }
    var selectedPreset by remember { mutableStateOf(DocTaskPreset.EXPLAIN_SIMPLY) }
    var docQuestionDraft by remember { mutableStateOf("") }
    var useLiveFacts by remember { mutableStateOf(false) }

    // Track which text field invoked voice transcription inside this tab
    var voiceTargetField by remember { mutableStateOf("doc") }
    var mascotAppliedNotice by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(audioTranscribeState) {
        if (audioTranscribeState is AudioTranscribeUiState.Success &&
            audioTranscribeState.target == AudioTranscribeTarget.HOMEWORK
        ) {
            if (voiceTargetField == "art") {
                artPrompt = if (artPrompt.isBlank()) {
                    audioTranscribeState.transcript
                } else {
                    "${artPrompt.trim()} ${audioTranscribeState.transcript}"
                }.take(240)
            } else {
                docQuestionDraft = if (docQuestionDraft.isBlank()) {
                    audioTranscribeState.transcript
                } else {
                    "${docQuestionDraft.trim()} ${audioTranscribeState.transcript}"
                }.take(240)
            }
            onResetAudioTranscribe()
        }
    }

    val artPhotoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            pickedArtUri = uri
            isEditMode = true
            onResetArtworkStudio()
        }
    }

    val docPickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            pickedDocUri = uri
            pickedDocMime = context.contentResolver.getType(uri).orEmpty().ifBlank { "application/pdf" }
            pickedDocName = queryDisplayName(context, uri)
            onResetDocHelper()
        }
    }

    val artQuickIdeas = listOf(
        "Watercolor treehouse in clouds ☁️🌳",
        "Cozy 3D puppy astronaut 🚀🐶",
        "Make the background a sunny meadow 🌻",
        "Add a sparkly wizard hat 🪄✨"
    )

    LazyColumn(
        modifier = modifier.testTag("docs_art_studio_list"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Wi-Fi Gating Banner
        item(key = "docs_art_wifi_banner") {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (connectivityStatus.isCloudAiAllowed) {
                        palette.waterSoft
                    } else {
                        palette.sunSoft
                    }
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("docs_art_wifi_banner")
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = if (connectivityStatus.isCloudAiAllowed) {
                            "${connectivityStatus.pillEmoji} Wi-Fi AI Studio Ready!"
                        } else {
                            "${connectivityStatus.pillEmoji} Wi-Fi Required for Advanced AI Tools"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (connectivityStatus.isCloudAiAllowed) {
                            "Paint custom Nano Banana artwork, scan PDFs & homework, or check live facts with Google Search!"
                        } else {
                            "Connect to Wi-Fi (or toggle Mobile Data AI in Guardian Mode) to paint Custom Art, scan PDFs, or search Live Facts. Saved books & Cozy Room still work 100% offline!"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // 1. Custom Artwork Studio (Prompt + Edit Photo via Nano Banana)
        item(key = "artwork_studio_card") {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = palette.creamSurface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("artwork_studio_card")
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Custom Artwork Studio 🎨✨",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Paint brand-new illustrations or pick a photo and tell Nano Banana how to remix it!",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = !isEditMode,
                            onClick = { isEditMode = false },
                            label = { Text("✨ Create New") },
                            modifier = Modifier.testTag("art_mode_create")
                        )
                        FilterChip(
                            selected = isEditMode,
                            onClick = { isEditMode = true },
                            label = { Text("🪄 Edit Photo") },
                            modifier = Modifier.testTag("art_mode_edit")
                        )
                    }

                    if (isEditMode) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (pickedArtUri != null) {
                                Box {
                                    AsyncImage(
                                        model = pickedArtUri,
                                        contentDescription = "Photo to edit",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(64.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                    )
                                    IconButton(
                                        onClick = { pickedArtUri = null },
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .size(28.dp)
                                    ) {
                                        Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surface) {
                                            Icon(
                                                Icons.Rounded.Close,
                                                contentDescription = "Remove picked photo",
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }
                            }
                            FilledTonalButton(
                                onClick = {
                                    artPhotoPicker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                enabled = artworkStudioState !is ArtworkStudioUiState.Generating,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("art_pick_photo_button")
                            ) {
                                Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(if (pickedArtUri == null) "Pick Photo to Edit 🖼️" else "Change Photo 🖼️")
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = artPrompt,
                            onValueChange = { artPrompt = it.take(240) },
                            label = { Text(if (isEditMode) "Edit Instructions 🪄" else "Artwork Prompt 🎨") },
                            placeholder = {
                                Text(
                                    if (isEditMode) "e.g., Turn sky into starry twilight & add sparkles"
                                    else "e.g., Cozy panda reading books in a mushroom library"
                                )
                            },
                            minLines = 2,
                            maxLines = 3,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("art_prompt_input")
                        )
                        VoiceTranscribeMicButton(
                            target = AudioTranscribeTarget.HOMEWORK,
                            isCloudAllowed = connectivityStatus.isCloudAiAllowed,
                            audioTranscribeState = audioTranscribeState,
                            onStartPrepare = {
                                voiceTargetField = "art"
                                mascotAppliedNotice = null
                            },
                            onRecordedAudio = onTranscribeAudio,
                            modifier = Modifier.testTag("art_voice_mic_button")
                        )
                    }

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(artQuickIdeas) { idea ->
                            SuggestionChip(
                                onClick = {
                                    artPrompt = idea
                                    if (idea.contains("background", ignoreCase = true) ||
                                        idea.contains("Add ", ignoreCase = true)
                                    ) {
                                        isEditMode = true
                                    }
                                },
                                label = { Text(idea) }
                            )
                        }
                    }

                    Button(
                        onClick = {
                            mascotAppliedNotice = null
                            onGenerateOrEditArtwork(
                                if (isEditMode) pickedArtUri else null,
                                artPrompt,
                                isEditMode
                            )
                        },
                        enabled = connectivityStatus.isCloudAiAllowed &&
                            artworkStudioState !is ArtworkStudioUiState.Generating &&
                            artPrompt.isNotBlank() &&
                            (!isEditMode || pickedArtUri != null),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("art_generate_button")
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = when {
                                !connectivityStatus.isCloudAiAllowed -> "Connect to Wi-Fi to Paint 📶"
                                isEditMode -> "Edit Photo with AI ✨"
                                else -> "Paint Artwork ✨"
                            },
                            maxLines = 1
                        )
                    }

                    when (artworkStudioState) {
                        is ArtworkStudioUiState.Generating -> {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.5.dp)
                                    Text("Painting your artwork (30–60s)... 🎨✨")
                                }
                            }
                        }
                        is ArtworkStudioUiState.Error -> {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.errorContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = artworkStudioState.message,
                                        color = MaterialTheme.colorScheme.onErrorContainer,
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                    OutlinedButton(onClick = onResetArtworkStudio) {
                                        Text("Dismiss")
                                    }
                                }
                            }
                        }
                        is ArtworkStudioUiState.Success -> {
                            Card(
                                shape = RoundedCornerShape(20.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("art_result_card")
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    AsyncImage(
                                        model = File(artworkStudioState.imagePath),
                                        contentDescription = "Generated artwork preview",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(220.dp)
                                            .clip(RoundedCornerShape(16.dp))
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        FilledTonalButton(
                                            onClick = { onShareArtwork(artworkStudioState.imagePath) },
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp)
                                                .testTag("art_share_button")
                                        ) {
                                            Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("Share 📤", maxLines = 1)
                                        }
                                        Button(
                                            onClick = {
                                                onApplyArtworkAsMascot(artworkStudioState.imagePath)
                                                mascotAppliedNotice = "✅ Set as your custom AI Mascot!"
                                            },
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp)
                                                .testTag("art_apply_mascot_button")
                                        ) {
                                            Icon(Icons.Rounded.Pets, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("Use Mascot 🐾", maxLines = 1)
                                        }
                                    }
                                    if (!mascotAppliedNotice.isNullOrBlank()) {
                                        Text(
                                            text = mascotAppliedNotice!!,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                        }
                        ArtworkStudioUiState.Idle -> Unit
                    }
                }
            }
        }

        // 2. Kid-Friendly PDF & Homework Doc Helper + Google Search Live Facts
        item(key = "doc_helper_card") {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("doc_helper_card")
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Homework & PDF Helper 📄🌐",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Pick a PDF worksheet, text note, or homework photo (under 15 MB) — or ask a science/history question!",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FilledTonalButton(
                            onClick = {
                                docPickerLauncher.launch(
                                    arrayOf("application/pdf", "text/plain", "image/*")
                                )
                            },
                            enabled = docHelperState !is DocHelperUiState.Loading,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("doc_pick_file_button")
                        ) {
                            Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (pickedDocUri == null) "Pick PDF / Note / Photo 📄" else "Change File 📄",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (pickedDocUri != null) {
                            OutlinedButton(
                                onClick = {
                                    pickedDocUri = null
                                    pickedDocMime = ""
                                    pickedDocName = ""
                                },
                                modifier = Modifier.height(48.dp)
                            ) {
                                Text("Clear")
                            }
                        }
                    }

                    if (pickedDocUri != null) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = palette.waterSoft,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Rounded.Description, contentDescription = null, modifier = Modifier.size(18.dp))
                                Text(
                                    text = pickedDocName.ifBlank { "Selected Document" },
                                    style = MaterialTheme.typography.labelLarge,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(DocTaskPreset.entries, key = { it.name }) { preset ->
                            FilterChip(
                                selected = selectedPreset == preset,
                                onClick = { selectedPreset = preset },
                                label = { Text("${preset.emoji} ${preset.label}") },
                                modifier = Modifier.testTag("doc_preset_${preset.name.lowercase()}")
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = docQuestionDraft,
                            onValueChange = { docQuestionDraft = it.take(240) },
                            label = { Text("Custom Question (Optional) 💬") },
                            placeholder = { Text("e.g., How do volcanoes work? or Check question #3") },
                            minLines = 2,
                            maxLines = 3,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("doc_question_input")
                        )
                        VoiceTranscribeMicButton(
                            target = AudioTranscribeTarget.HOMEWORK,
                            isCloudAllowed = connectivityStatus.isCloudAiAllowed,
                            audioTranscribeState = audioTranscribeState,
                            onStartPrepare = { voiceTargetField = "doc" },
                            onRecordedAudio = onTranscribeAudio,
                            modifier = Modifier.testTag("doc_voice_mic_button")
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FilterChip(
                            selected = useLiveFacts,
                            onClick = { useLiveFacts = !useLiveFacts },
                            leadingIcon = {
                                Icon(Icons.Rounded.Public, contentDescription = null, modifier = Modifier.size(16.dp))
                            },
                            label = { Text("🌐 Live Facts (Google Search)") },
                            modifier = Modifier.testTag("doc_live_facts_toggle")
                        )
                    }

                    Button(
                        onClick = {
                            val combinedInstruction = buildString {
                                append(selectedPreset.instruction)
                                if (docQuestionDraft.isNotBlank()) {
                                    append("\nChild's specific question: ${docQuestionDraft.trim()}")
                                }
                            }
                            onAnalyzeDocument(
                                pickedDocUri,
                                pickedDocMime,
                                pickedDocName,
                                combinedInstruction,
                                useLiveFacts
                            )
                        },
                        enabled = connectivityStatus.isCloudAiAllowed &&
                            docHelperState !is DocHelperUiState.Loading &&
                            (pickedDocUri != null || docQuestionDraft.isNotBlank()),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("doc_analyze_button")
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (!connectivityStatus.isCloudAiAllowed) {
                                "Connect to Wi-Fi to Analyze 📶"
                            } else {
                                "Help Me Understand, $childName! ✨"
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    if (audioTranscribeState is AudioTranscribeUiState.Error &&
                        audioTranscribeState.target == AudioTranscribeTarget.HOMEWORK
                    ) {
                        Text(
                            text = audioTranscribeState.message,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.error
                        )
                    }

                    when (docHelperState) {
                        is DocHelperUiState.Loading -> {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = palette.waterSoft,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.5.dp)
                                    Text("Reading & thinking fast for $childName... ⚡✨")
                                }
                            }
                        }
                        is DocHelperUiState.Streaming -> {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = palette.creamSurface,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "${docHelperState.text} ⚡",
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.padding(14.dp)
                                )
                            }
                        }
                        is DocHelperUiState.Success -> {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = palette.creamSurface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("doc_result_card")
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "📚 Notes: ${docHelperState.fileName}",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.weight(1f)
                                        )
                                        OutlinedButton(
                                            onClick = { onSpeakReply(docHelperState.text) },
                                            contentPadding = PaddingValues(horizontal = 10.dp),
                                            modifier = Modifier.height(36.dp)
                                        ) {
                                            Icon(
                                                Icons.AutoMirrored.Rounded.VolumeUp,
                                                contentDescription = "Read notes aloud",
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(Modifier.width(4.dp))
                                            Text("Read 🔊", style = MaterialTheme.typography.labelSmall)
                                        }
                                    }
                                    Text(
                                        text = docHelperState.text,
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                    if (docHelperState.sources.isNotEmpty() || !docHelperState.searchEntryHtml.isNullOrBlank()) {
                                        GroundingSourcesRow(sources = docHelperState.sources)
                                    }
                                }
                            }
                        }
                        is DocHelperUiState.Error -> {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.errorContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = docHelperState.message,
                                        color = MaterialTheme.colorScheme.onErrorContainer,
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                    OutlinedButton(onClick = onResetDocHelper) {
                                        Text("Dismiss")
                                    }
                                }
                            }
                        }
                        DocHelperUiState.Idle -> Unit
                    }
                }
            }
        }
    }
}

@Composable
fun VoiceTranscribeMicButton(
    target: AudioTranscribeTarget,
    isCloudAllowed: Boolean,
    audioTranscribeState: AudioTranscribeUiState,
    onRecordedAudio: (filePath: String, target: AudioTranscribeTarget) -> Unit,
    onStartPrepare: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val recorder = remember { VoiceRecorderHelper(context) }
    var isRecording by remember { mutableStateOf(false) }
    val isTranscribing = audioTranscribeState is AudioTranscribeUiState.Transcribing &&
        audioTranscribeState.target == target

    DisposableEffect(Unit) {
        onDispose {
            recorder.cancelAndDelete()
        }
    }

    val beginRecording = {
        onStartPrepare()
        val started = recorder.startRecording {
            val file = recorder.stopAndReturnFile()
            isRecording = false
            if (file != null) {
                onRecordedAudio(file.absolutePath, target)
            }
        }
        isRecording = started
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            beginRecording()
        }
    }

    FilledTonalIconButton(
        onClick = {
            if (isTranscribing) return@FilledTonalIconButton
            if (isRecording) {
                val recordedFile = recorder.stopAndReturnFile()
                isRecording = false
                if (recordedFile != null) {
                    onRecordedAudio(recordedFile.absolutePath, target)
                }
            } else {
                val granted = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.RECORD_AUDIO
                ) == PackageManager.PERMISSION_GRANTED
                if (granted) {
                    beginRecording()
                } else {
                    micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                }
            }
        },
        enabled = isCloudAllowed && !isTranscribing,
        colors = IconButtonDefaults.filledTonalIconButtonColors(
            containerColor = if (isRecording) {
                MaterialTheme.colorScheme.errorContainer
            } else {
                MaterialTheme.colorScheme.secondaryContainer
            }
        ),
        modifier = modifier.size(48.dp)
    ) {
        when {
            isTranscribing -> CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
            isRecording -> Icon(
                imageVector = Icons.Rounded.Stop,
                contentDescription = "Stop voice recording",
                tint = MaterialTheme.colorScheme.error
            )
            else -> Icon(
                imageVector = Icons.Rounded.Mic,
                contentDescription = "Voice to text"
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GroundingSourcesRow(
    sources: List<GroundingSource>,
    modifier: Modifier = Modifier
) {
    val uriHandler = LocalUriHandler.current
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = "🌐 Grounded Sources via Google Search",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
        if (sources.isNotEmpty()) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                sources.forEach { src ->
                    AssistChip(
                        onClick = { runCatching { uriHandler.openUri(src.url) } },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Link,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp)
                            )
                        },
                        label = {
                            Text(
                                text = src.title.take(28),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    )
                }
            }
        }
    }
}

private fun queryDisplayName(context: android.content.Context, uri: Uri): String {
    return runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0) cursor.getString(idx) else null
            } else null
        }
    }.getOrNull()?.takeIf { it.isNotBlank() }
        ?: uri.lastPathSegment?.substringAfterLast('/')
        ?: "Document"
}
