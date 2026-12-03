package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.data.ConnectivityStatus
import com.example.model.GeneratedStorybook
import com.example.model.MascotConfig
import com.example.model.STORYBOOK_PAGE_COUNT_OPTIONS
import com.example.model.StorybookArtStyle
import com.example.model.StorybookPageStatus
import com.example.model.storybookIdeaStarters
import com.example.ui.theme.LocalWellnessPalette
import com.example.viewmodel.AudioTranscribeTarget
import com.example.viewmodel.AudioTranscribeUiState
import com.example.viewmodel.StorybookGenState
import java.io.File

@Composable
fun StorybookStudioSection(
    childName: String,
    mascot: MascotConfig,
    storybooks: List<GeneratedStorybook>,
    genState: StorybookGenState,
    isOnline: Boolean,
    isStoryPlaying: Boolean,
    onCreateStorybook: (idea: String, pageCount: Int, artStyle: StorybookArtStyle) -> Unit,
    onFinishRemainingPages: (GeneratedStorybook) -> Unit,
    onRetryPage: (GeneratedStorybook, pageNumber: Int) -> Unit,
    onCancelGeneration: () -> Unit,
    onResetGenState: () -> Unit,
    onDeleteStorybook: (String) -> Unit,
    onShareStorybookPdf: (GeneratedStorybook) -> Unit,
    onReadAloud: (GeneratedStorybook, startPageIndex: Int) -> Unit,
    onStopAloud: () -> Unit,
    connectivityStatus: ConnectivityStatus = ConnectivityStatus(),
    audioTranscribeState: AudioTranscribeUiState = AudioTranscribeUiState.Idle,
    onTranscribeAudio: (filePath: String, target: AudioTranscribeTarget) -> Unit = { _, _ -> },
    onResetAudioTranscribe: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val palette = LocalWellnessPalette.current
    var ideaDraft by remember { mutableStateOf(storybookIdeaStarters.first().prompt) }
    var selectedPages by remember { mutableIntStateOf(10) }
    var selectedStyle by remember { mutableStateOf(StorybookArtStyle.WATERCOLOR) }
    var openBookId by remember { mutableStateOf<String?>(null) }

    val isBusy = genState is StorybookGenState.WritingScript || genState is StorybookGenState.Illustrating
    val cloudAllowed = connectivityStatus.isCloudAiAllowed && isOnline

    LaunchedEffect(audioTranscribeState) {
        if (audioTranscribeState is AudioTranscribeUiState.Success &&
            audioTranscribeState.target == AudioTranscribeTarget.STORY_IDEA
        ) {
            ideaDraft = audioTranscribeState.transcript.take(220)
            onResetAudioTranscribe()
        }
    }

    val activeReaderBook = remember(openBookId, storybooks, genState) {
        val targetId = openBookId ?: return@remember null
        val liveGenBook = when (genState) {
            is StorybookGenState.Illustrating -> genState.book.takeIf { it.id == targetId }
            is StorybookGenState.Completed -> genState.book.takeIf { it.id == targetId }
            else -> null
        }
        liveGenBook ?: storybooks.firstOrNull { it.id == targetId }
    }

    LazyColumn(
        modifier = modifier.testTag("storybook_studio_list"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "storybook_creator_card") {
            Card(
                shape = RoundedCornerShape(26.dp),
                colors = CardDefaults.cardColors(containerColor = palette.creamSurface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "AI Picture Storybook Maker 📖✨",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Make a 10–20 page illustrated book starring $childName & ${mascot.name}, then read offline or export PDF!",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (cloudAllowed) palette.waterSoft else palette.sunSoft
                        ) {
                            Text(
                                text = if (cloudAllowed) "Nano Banana 🎨" else "Offline Shelf 📥",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = ideaDraft,
                            onValueChange = { ideaDraft = it.take(220) },
                            label = { Text("Your Story Idea 💡") },
                            placeholder = { Text("e.g., A bunny and tree buddy sailing a marshmallow boat!") },
                            minLines = 2,
                            maxLines = 3,
                            enabled = !isBusy,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("storybook_idea_input")
                        )
                        VoiceTranscribeMicButton(
                            target = AudioTranscribeTarget.STORY_IDEA,
                            isCloudAllowed = cloudAllowed && !isBusy,
                            audioTranscribeState = audioTranscribeState,
                            onRecordedAudio = onTranscribeAudio,
                            modifier = Modifier.testTag("storybook_voice_idea_button")
                        )
                    }

                    Text(
                        text = "Quick Story Starters ✨",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(storybookIdeaStarters, key = { it.title }) { starter ->
                            SuggestionChip(
                                onClick = { if (!isBusy) ideaDraft = starter.prompt },
                                label = { Text("${starter.emoji} ${starter.title}") }
                            )
                        }
                    }

                    Text(
                        text = "Book Length (10–20 Pages) 📄",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(STORYBOOK_PAGE_COUNT_OPTIONS) { count ->
                            FilterChip(
                                selected = selectedPages == count,
                                onClick = { if (!isBusy) selectedPages = count },
                                label = { Text("$count Pages") },
                                modifier = Modifier.testTag("storybook_pages_$count")
                            )
                        }
                    }

                    Text(
                        text = "Illustration Style 🎨",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(StorybookArtStyle.entries, key = { it.id }) { style ->
                            FilterChip(
                                selected = selectedStyle == style,
                                onClick = { if (!isBusy) selectedStyle = style },
                                label = { Text("${style.emoji} ${style.label}") },
                                modifier = Modifier.testTag("storybook_style_${style.id}")
                            )
                        }
                    }

                    Button(
                        onClick = { onCreateStorybook(ideaDraft, selectedPages, selectedStyle) },
                        enabled = !isBusy && ideaDraft.isNotBlank(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("create_storybook_button")
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Create $selectedPages-Page Illustrated Book ✨",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        if (genState !is StorybookGenState.Idle) {
            item(key = "storybook_gen_status") {
                StorybookProgressCard(
                    genState = genState,
                    onOpenReader = { openBookId = it.id },
                    onSharePdf = onShareStorybookPdf,
                    onCancel = onCancelGeneration,
                    onDismiss = onResetGenState
                )
            }
        }

        item(key = "storybook_shelf_header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "My Offline Bookshelf (${storybooks.size}) 📚",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Surface(
                    shape = RoundedCornerShape(50),
                    color = palette.waterSoft
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DownloadDone,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Saved On Device",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }

        if (storybooks.isEmpty()) {
            item(key = "storybook_empty_shelf") {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("📖✨", style = MaterialTheme.typography.displaySmall)
                        Text(
                            text = "Your Offline Shelf is Ready!",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Type any cozy story idea above and tap Create. Every page illustration & story saves to your device for offline reading and PDF download!",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        } else {
            items(storybooks, key = { it.id }) { book ->
                OfflineStorybookCard(
                    book = book,
                    isOnline = isOnline,
                    isBusy = isBusy,
                    onOpenReader = { openBookId = book.id },
                    onSharePdf = { onShareStorybookPdf(book) },
                    onFinishRemaining = { onFinishRemainingPages(book) },
                    onDelete = { onDeleteStorybook(book.id) }
                )
            }
        }
    }

    if (activeReaderBook != null) {
        StorybookReaderDialog(
            book = activeReaderBook,
            isOnline = isOnline,
            isStoryPlaying = isStoryPlaying,
            onRetryPage = { pageNumber -> onRetryPage(activeReaderBook, pageNumber) },
            onSharePdf = { onShareStorybookPdf(activeReaderBook) },
            onReadAloud = { startIdx -> onReadAloud(activeReaderBook, startIdx) },
            onStopAloud = onStopAloud,
            onDismiss = {
                onStopAloud()
                openBookId = null
            }
        )
    }
}

@Composable
private fun StorybookProgressCard(
    genState: StorybookGenState,
    onOpenReader: (GeneratedStorybook) -> Unit,
    onSharePdf: (GeneratedStorybook) -> Unit,
    onCancel: () -> Unit,
    onDismiss: () -> Unit
) {
    val palette = LocalWellnessPalette.current
    when (genState) {
        StorybookGenState.Idle -> Unit
        is StorybookGenState.WritingScript -> {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = palette.waterSoft),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("storybook_progress_card")
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(26.dp), strokeWidth = 3.dp)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Writing ${genState.pageCount}-page story fast ⚡",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Crafting scenes for every page...",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    OutlinedButton(onClick = onCancel, modifier = Modifier.height(48.dp)) {
                        Text("Stop")
                    }
                }
            }
        }
        is StorybookGenState.Illustrating -> {
            val ready = genState.book.readyIllustrationsCount
            val progress = (genState.activePageNumber.toFloat() / genState.totalPages.coerceAtLeast(1).toFloat()).coerceIn(0.05f, 1f)
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = palette.sunSoft),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("storybook_progress_card")
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "🎨 Painting Page ${genState.activePageNumber}/${genState.totalPages}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "$ready ready offline 📥",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(50))
                    )
                    Text(
                        text = "\"${genState.book.title}\" is saving page-by-page so you can start reading right now!",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilledTonalButton(
                            onClick = { onOpenReader(genState.book) },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                        ) {
                            Text("Read While Painting 📖", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        OutlinedButton(onClick = onCancel, modifier = Modifier.height(48.dp)) {
                            Text("Pause")
                        }
                    }
                }
            }
        }
        is StorybookGenState.Completed -> {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("storybook_completed_card")
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "🎉 \"${genState.book.title}\" Saved Offline!",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text(
                        text = "${genState.book.readyIllustrationsCount}/${genState.book.pages.size} pages illustrated & cached on your device.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { onOpenReader(genState.book) },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                        ) {
                            Text("Open Book 📖")
                        }
                        FilledTonalButton(
                            onClick = { onSharePdf(genState.book) },
                            modifier = Modifier.height(48.dp)
                        ) {
                            Text("PDF 📄")
                        }
                        OutlinedButton(
                            onClick = onDismiss,
                            modifier = Modifier.height(48.dp)
                        ) {
                            Text("OK")
                        }
                    }
                }
            }
        }
        is StorybookGenState.Error -> {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = genState.message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedButton(onClick = onDismiss, modifier = Modifier.height(48.dp)) {
                        Text("OK")
                    }
                }
            }
        }
    }
}

@Composable
private fun OfflineStorybookCard(
    book: GeneratedStorybook,
    isOnline: Boolean,
    isBusy: Boolean,
    onOpenReader: () -> Unit,
    onSharePdf: () -> Unit,
    onFinishRemaining: () -> Unit,
    onDelete: () -> Unit
) {
    val palette = LocalWellnessPalette.current
    val coverFile = remember(book.coverImagePath) {
        if (book.coverImagePath.isNotBlank()) File(book.coverImagePath).takeIf { it.exists() } else null
    }
    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("storybook_card_${book.id}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (coverFile != null) {
                    AsyncImage(
                        model = coverFile,
                        contentDescription = "${book.title} cover art",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(78.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp))
                    )
                } else {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = palette.waterSoft,
                        modifier = Modifier.size(78.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(book.artStyle.emoji, style = MaterialTheme.typography.headlineLarge)
                        }
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = book.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${book.pages.size} pages • ${book.artStyle.label}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = palette.creamSurface
                    ) {
                        Text(
                            text = "${book.readyIllustrationsCount}/${book.pages.size} illustrated • Offline Ready 📥",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }

                IconButton(
                    onClick = onDelete,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("storybook_delete_${book.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "Delete storybook",
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onOpenReader,
                    contentPadding = PaddingValues(horizontal = 10.dp),
                    modifier = Modifier
                        .weight(1.2f)
                        .height(48.dp)
                        .testTag("storybook_read_${book.id}")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.MenuBook, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Read 📖", maxLines = 1)
                }
                FilledTonalButton(
                    onClick = onSharePdf,
                    contentPadding = PaddingValues(horizontal = 10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("storybook_pdf_${book.id}")
                ) {
                    Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("PDF 📄", maxLines = 1)
                }
                if (book.hasPendingOrFailedIllustrations && isOnline) {
                    OutlinedButton(
                        onClick = onFinishRemaining,
                        enabled = !isBusy,
                        contentPadding = PaddingValues(horizontal = 10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("storybook_finish_${book.id}")
                    ) {
                        Icon(Icons.Rounded.Brush, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Paint 🎨", maxLines = 1)
                    }
                }
            }
        }
    }
}

@Composable
fun StorybookReaderDialog(
    book: GeneratedStorybook,
    isOnline: Boolean,
    isStoryPlaying: Boolean,
    onRetryPage: (pageNumber: Int) -> Unit,
    onSharePdf: () -> Unit,
    onReadAloud: (startPageIndex: Int) -> Unit,
    onStopAloud: () -> Unit,
    onDismiss: () -> Unit
) {
    val palette = LocalWellnessPalette.current
    val pages = book.pages
    var currentIndex by remember(book.id) { mutableIntStateOf(0) }
    val safeIndex = currentIndex.coerceIn(0, (pages.size - 1).coerceAtLeast(0))
    val currentPage = pages.getOrNull(safeIndex)

    DisposableEffect(Unit) {
        onDispose { onStopAloud() }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .testTag("storybook_reader_dialog"),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 640.dp)
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("storybook_reader_close")
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close storybook reader")
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = book.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Page ${safeIndex + 1} of ${pages.size.coerceAtLeast(1)} • ${book.artStyle.label}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        IconButton(
                            onClick = onSharePdf,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("reader_pdf_button")
                        ) {
                            Icon(Icons.Rounded.PictureAsPdf, contentDescription = "Export or share PDF")
                        }
                        IconButton(
                            onClick = {
                                if (isStoryPlaying) onStopAloud() else onReadAloud(safeIndex)
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("reader_aloud_button")
                        ) {
                            Icon(
                                imageVector = if (isStoryPlaying) Icons.Rounded.Stop else Icons.AutoMirrored.Rounded.VolumeUp,
                                contentDescription = if (isStoryPlaying) "Stop reading aloud" else "Read page aloud",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }

                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(pages.indices.toList()) { idx ->
                        val p = pages[idx]
                        val selected = idx == safeIndex
                        val badge = when (p.status) {
                            StorybookPageStatus.READY -> ""
                            StorybookPageStatus.GENERATING -> " 🎨"
                            StorybookPageStatus.FAILED -> " ⚠️"
                            StorybookPageStatus.PENDING -> " ⏳"
                        }
                        FilterChip(
                            selected = selected,
                            onClick = { currentIndex = idx },
                            label = { Text("${idx + 1}$badge") }
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (currentPage != null) {
                        val imageFile = remember(currentPage.localImagePath) {
                            if (currentPage.localImagePath.isNotBlank()) File(currentPage.localImagePath).takeIf { it.exists() } else null
                        }
                        Card(
                            shape = RoundedCornerShape(24.dp),
                            colors = CardDefaults.cardColors(containerColor = palette.creamSurface),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            if (currentPage.status == StorybookPageStatus.READY && imageFile != null) {
                                AsyncImage(
                                    model = imageFile,
                                    contentDescription = "Storybook page ${currentPage.pageNumber} illustration",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 240.dp, max = 330.dp)
                                        .clip(RoundedCornerShape(24.dp))
                                )
                            } else {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(240.dp)
                                        .padding(20.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    when (currentPage.status) {
                                        StorybookPageStatus.GENERATING -> {
                                            CircularProgressIndicator(modifier = Modifier.size(34.dp))
                                            Spacer(Modifier.height(10.dp))
                                            Text(
                                                text = "Nano Banana is painting Page ${currentPage.pageNumber}... 🎨",
                                                style = MaterialTheme.typography.titleSmall,
                                                textAlign = TextAlign.Center
                                            )
                                        }
                                        StorybookPageStatus.FAILED -> {
                                            Text("⚠️", style = MaterialTheme.typography.headlineLarge)
                                            Spacer(Modifier.height(6.dp))
                                            Text(
                                                text = currentPage.errorNote.ifBlank { "Illustration could not load for this page." },
                                                style = MaterialTheme.typography.bodyMedium,
                                                textAlign = TextAlign.Center,
                                                color = MaterialTheme.colorScheme.error
                                            )
                                            if (isOnline) {
                                                Spacer(Modifier.height(10.dp))
                                                FilledTonalButton(
                                                    onClick = { onRetryPage(currentPage.pageNumber) },
                                                    modifier = Modifier.height(48.dp)
                                                ) {
                                                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                                    Spacer(Modifier.width(6.dp))
                                                    Text("Retry Page 🎨")
                                                }
                                            }
                                        }
                                        else -> {
                                            Surface(shape = CircleShape, color = palette.waterSoft, modifier = Modifier.size(56.dp)) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Text(book.artStyle.emoji, style = MaterialTheme.typography.headlineMedium)
                                                }
                                            }
                                            Spacer(Modifier.height(10.dp))
                                            Text(
                                                text = "Page ${currentPage.pageNumber} art is waiting to be painted.",
                                                style = MaterialTheme.typography.bodyMedium,
                                                textAlign = TextAlign.Center
                                            )
                                            if (isOnline) {
                                                Spacer(Modifier.height(10.dp))
                                                FilledTonalButton(
                                                    onClick = { onRetryPage(currentPage.pageNumber) },
                                                    modifier = Modifier.height(48.dp)
                                                ) {
                                                    Text("Paint This Page 🎨")
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        Card(
                            shape = RoundedCornerShape(24.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "Page ${currentPage.pageNumber}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = currentPage.narrationText,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = { if (safeIndex > 0) currentIndex = safeIndex - 1 },
                        enabled = safeIndex > 0,
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("reader_prev_page")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text("Prev")
                    }
                    Button(
                        onClick = { if (safeIndex < pages.lastIndex) currentIndex = safeIndex + 1 },
                        enabled = safeIndex < pages.lastIndex,
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("reader_next_page")
                    ) {
                        Text(if (safeIndex == pages.lastIndex) "The End 🎉" else "Next")
                        if (safeIndex < pages.lastIndex) {
                            Spacer(Modifier.width(4.dp))
                            Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null)
                        }
                    }
                }
            }
        }
    }
}
