package com.example.ui

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import com.example.ui.theme.LucideIcons
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.data.ConnectivityStatus
import com.example.data.LifeBuddyRepository
import com.example.model.AchievementBadge
import com.example.model.AiGenerated3dProp
import com.example.model.BuddyRewardItem
import com.example.model.BuddyVoicePersona
import com.example.model.CozyRoomState
import com.example.model.CustomVoiceSlot
import com.example.model.DailyHabitLog
import com.example.model.DailyScreenTimeState
import com.example.model.DreamCheckInEntry
import com.example.model.FamilyLeaderboardEntry
import com.example.model.GeneratedStorybook
import com.example.model.Mascot3dMaterialFinish
import com.example.model.MascotAccessory
import com.example.model.MascotBondState
import com.example.model.MascotConfig
import com.example.model.MascotHabitat
import com.example.model.MascotInventory
import com.example.model.MascotMood
import com.example.model.MascotOutfit
import com.example.model.MascotPetPal
import com.example.model.MascotRoomDecor
import com.example.model.MascotRoomEffect
import com.example.model.MascotTreat
import com.example.model.RoomFurnitureItem
import com.example.model.RoomViewMode
import com.example.model.StarRewardsState
import com.example.model.StorybookArtStyle
import com.example.model.StreakState
import com.example.model.UserProfile
import com.example.model.VoicePreferencesState
import com.example.model.offlineStarterRoomCatalog
import com.example.ui.motion.LocalMotionPolicy
import com.example.ui.motion.MotionSprings
import com.example.ui.motion.rememberHapticChoreographer
import com.example.ui.theme.LocalWellnessPalette
import com.example.viewmodel.AiSculptUiState
import com.example.viewmodel.ArtworkStudioUiState
import com.example.viewmodel.AudioTranscribeTarget
import com.example.viewmodel.AudioTranscribeUiState
import com.example.viewmodel.BuddyChatMessage
import com.example.viewmodel.DocHelperUiState
import com.example.viewmodel.LiveVoiceState
import com.example.viewmodel.MascotImageGenState
import com.example.viewmodel.MascotUpdateState
import com.example.viewmodel.StorybookGenState
import java.io.File

@Composable
fun ProgressAndBuddyScreen(
    profile: UserProfile,
    habitLogs: List<DailyHabitLog>,
    achievements: List<AchievementBadge>,
    mascot: MascotConfig,
    mascotMood: MascotMood,
    mascotUpdateState: MascotUpdateState,
    mascotImageGenState: MascotImageGenState = MascotImageGenState.Idle,
    chatMessages: List<BuddyChatMessage>,
    isChatSending: Boolean,
    chatError: String?,
    liveVoiceState: LiveVoiceState = LiveVoiceState.Idle,
    starRewardsState: StarRewardsState = StarRewardsState(),
    streakState: StreakState = StreakState(),
    mascotInventory: MascotInventory = MascotInventory(),
    mascotBondState: MascotBondState = MascotBondState(),
    cozyRoomState: CozyRoomState = CozyRoomState(),
    roomCatalogItems: List<RoomFurnitureItem> = offlineStarterRoomCatalog,
    isRoomCatalogSyncing: Boolean = false,
    storybooks: List<GeneratedStorybook> = emptyList(),
    storybookGenState: StorybookGenState = StorybookGenState.Idle,
    isStorybookAudioPlaying: Boolean = false,
    familyLeaderboard: List<FamilyLeaderboardEntry> = emptyList(),
    dreamEntries: List<DreamCheckInEntry> = emptyList(),
    screenTime: DailyScreenTimeState = DailyScreenTimeState(),
    initialTab: Int = 0,
    isOnline: Boolean = true,
    connectivityStatus: ConnectivityStatus = ConnectivityStatus(),
    audioTranscribeState: AudioTranscribeUiState = AudioTranscribeUiState.Idle,
    artworkStudioState: ArtworkStudioUiState = ArtworkStudioUiState.Idle,
    docHelperState: DocHelperUiState = DocHelperUiState.Idle,
    aiSculptState: AiSculptUiState = AiSculptUiState.Idle,
    activeAi3dProp: AiGenerated3dProp? = null,
    selected3dFinish: Mascot3dMaterialFinish = Mascot3dMaterialFinish.PLUSH_FUR,
    onSaveMascot: (MascotConfig) -> Unit,
    onRefreshMascotUpdate: () -> Unit,
    onPetMascot: (Boolean) -> Unit = {},
    onFeedTreat: (MascotTreat) -> Unit = {},
    onBuyOrPlaceFurniture: (RoomFurnitureItem) -> Unit = {},
    onMoveFurniture: (instanceId: String, xFraction: Float, yFraction: Float) -> Unit = { _, _, _ -> },
    onBringFurnitureFront: (instanceId: String) -> Unit = {},
    onFlipFurniture: (instanceId: String) -> Unit = {},
    onStowFurniture: (instanceId: String) -> Unit = {},
    onChangeWallpaper: (String) -> Unit = {},
    onSetRoomViewMode: (RoomViewMode) -> Unit = {},
    onTidyRoom: () -> Unit = {},
    onSyncRoomCatalog: () -> Unit = {},
    onCreateStorybook: (idea: String, pageCount: Int, artStyle: StorybookArtStyle) -> Unit = { _, _, _ -> },
    onFinishRemainingStorybookPages: (GeneratedStorybook) -> Unit = {},
    onRetryStorybookPage: (GeneratedStorybook, Int) -> Unit = { _, _ -> },
    onCancelStorybookGen: () -> Unit = {},
    onResetStorybookGen: () -> Unit = {},
    onDeleteStorybook: (String) -> Unit = {},
    onShareStorybookPdf: (GeneratedStorybook) -> Unit = {},
    onReadStorybookAloud: (GeneratedStorybook, Int) -> Unit = { _, _ -> },
    onStopStorybookAloud: () -> Unit = {},
    onClaimTrophy: (AchievementBadge) -> Unit = {},
    onBuyFreezeShield: () -> Unit = {},
    onBuyOrEquipAccessory: (MascotAccessory) -> Unit = { onSaveMascot(mascot.copy(accessory = it)) },
    onBuyOrEquipOutfit: (MascotOutfit) -> Unit = { onSaveMascot(mascot.copy(outfit = it)) },
    onBuyOrEquipPetPal: (MascotPetPal) -> Unit = { onSaveMascot(mascot.copy(petPal = it)) },
    onBuyOrEquipRoomEffect: (MascotRoomEffect) -> Unit = { onSaveMascot(mascot.copy(roomEffect = it)) },
    onBuyOrEquipDecor: (MascotRoomDecor) -> Unit = { onSaveMascot(mascot.copy(roomDecor = it)) },
    onBuyOrEquipHabitat: (MascotHabitat) -> Unit = { onSaveMascot(mascot.copy(habitat = it)) },
    onGenerateMascotFromImage: (Uri?, String) -> Unit = { _, _ -> },
    onResetMascotImageGen: () -> Unit = {},
    onSelect3dFinish: (Mascot3dMaterialFinish) -> Unit = {},
    onSculpt3dProp: (String, Mascot3dMaterialFinish, Boolean) -> Unit = { _, _, _ -> },
    onClearAi3dProp: () -> Unit = {},
    onResetAiSculptState: () -> Unit = {},
    onSendChat: (String) -> Unit,
    onSendChatWithSearch: (String, Boolean) -> Unit = { msg, _ -> onSendChat(msg) },
    onTranscribeAudio: (String, AudioTranscribeTarget) -> Unit = { _, _ -> },
    onResetAudioTranscribe: () -> Unit = {},
    onGenerateOrEditArtwork: (Uri?, String, Boolean) -> Unit = { _, _, _ -> },
    onResetArtworkStudio: () -> Unit = {},
    onShareArtwork: (String) -> Unit = {},
    onApplyArtworkAsMascot: (String) -> Unit = {},
    onAnalyzeDocument: (Uri?, String, String, String, Boolean) -> Unit = { _, _, _, _, _ -> },
    onResetDocHelper: () -> Unit = {},
    onSpeakReply: (String) -> Unit = {},
    onStartLiveVoice: () -> Unit = {},
    onStopLiveVoice: () -> Unit = {},
    onDismissLiveVoiceError: () -> Unit = {},
    voicePrefs: VoicePreferencesState = VoicePreferencesState(),
    voiceCheerEnabled: Boolean = true,
    onToggleVoiceCheer: (Boolean) -> Unit = {},
    onSelectVoicePersona: (BuddyVoicePersona) -> Unit = {},
    onPreviewVoicePersona: (BuddyVoicePersona) -> Unit = {},
    onTogglePreferCustomVoice: (Boolean) -> Unit = {},
    onCreateVoiceTarget: (CustomVoiceSlot) -> File = { File("") },
    onSaveCustomVoiceClip: (CustomVoiceSlot, String) -> Unit = { _, _ -> },
    onPlayCustomVoiceClip: (CustomVoiceSlot) -> Unit = {},
    onDeleteCustomVoiceClip: (CustomVoiceSlot) -> Unit = {},
    onDownloadStorybookPdf: (GeneratedStorybook) -> Unit = {},
    onRedeemRewardWithPin: (BuddyRewardItem, String) -> Boolean = { _, _ -> false },
    modifier: Modifier = Modifier
) {
    var selectedTab by remember { mutableIntStateOf(initialTab) }
    LaunchedEffect(initialTab) {
        selectedTab = initialTab
    }

    val activeHub = when (selectedTab) {
        0, 6 -> 0 // Progress & Rewards
        1, 2, 4 -> 1 // Mascot, 3D Room & Boutique
        3, 7 -> 2 // Storybooks & Docs/Art
        else -> 3 // Buddy Chat (5) & Voice Studio (8)
    }

    val motionPolicy = LocalMotionPolicy.current
    val haptics = rememberHapticChoreographer()

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isWideTablet = maxWidth >= 700.dp
        val maxContentWidth = if (isWideTablet) 1040.dp else 640.dp

        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Clean 4-Hub Primary Switcher
            Row(
                modifier = Modifier
                    .widthIn(max = maxContentWidth)
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = activeHub == 0,
                    onClick = {
                        haptics.tick()
                        if (activeHub != 0) selectedTab = 0
                    },
                    leadingIcon = { Icon(LucideIcons.Award, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = { Text("Progress & Gifts") },
                    modifier = Modifier.testTag("studio_hub_progress")
                )
                FilterChip(
                    selected = activeHub == 1,
                    onClick = {
                        haptics.tick()
                        if (activeHub != 1) selectedTab = 1
                    },
                    leadingIcon = { Icon(LucideIcons.Cat, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = { Text("Mascot & 3D Room") },
                    modifier = Modifier.testTag("studio_hub_mascot")
                )
                FilterChip(
                    selected = activeHub == 2,
                    onClick = {
                        haptics.tick()
                        if (activeHub != 2) selectedTab = 3
                    },
                    leadingIcon = { Icon(LucideIcons.BookOpen, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = { Text("Stories & Art") },
                    modifier = Modifier.testTag("studio_hub_creative")
                )
                FilterChip(
                    selected = activeHub == 3,
                    onClick = {
                        haptics.tick()
                        if (activeHub != 3) selectedTab = 5
                    },
                    leadingIcon = { Icon(LucideIcons.MessageCircle, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = { Text("Buddy & Voice") },
                    modifier = Modifier.testTag("studio_hub_buddy")
                )
            }

            // Focused sub-mode pills inside the active Hub
            Row(
                modifier = Modifier
                    .widthIn(max = maxContentWidth)
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                when (activeHub) {
                    0 -> {
                        FilterChip(
                            selected = selectedTab == 0,
                            onClick = { selectedTab = 0 },
                            leadingIcon = { Icon(LucideIcons.Activity, contentDescription = null, modifier = Modifier.size(15.dp)) },
                            label = { Text("Charts & Trophies") },
                            modifier = Modifier.testTag("progress_overview_tab")
                        )
                        FilterChip(
                            selected = selectedTab == 6,
                            onClick = { selectedTab = 6 },
                            leadingIcon = { Icon(LucideIcons.Gift, contentDescription = null, modifier = Modifier.size(15.dp)) },
                            label = { Text("Rewards (${starRewardsState.starBalance}⭐)") },
                            modifier = Modifier.testTag("rewards_shop_tab")
                        )
                    }
                    1 -> {
                        FilterChip(
                            selected = selectedTab == 1,
                            onClick = { selectedTab = 1 },
                            leadingIcon = { Icon(LucideIcons.Cat, contentDescription = null, modifier = Modifier.size(15.dp)) },
                            label = { Text("Mascot 3D") },
                            modifier = Modifier.testTag("mascot_studio_tab")
                        )
                        FilterChip(
                            selected = selectedTab == 2,
                            onClick = { selectedTab = 2 },
                            leadingIcon = { Icon(LucideIcons.Armchair, contentDescription = null, modifier = Modifier.size(15.dp)) },
                            label = { Text("Cozy Room") },
                            modifier = Modifier.testTag("cozy_room_tab")
                        )
                        FilterChip(
                            selected = selectedTab == 4,
                            onClick = { selectedTab = 4 },
                            leadingIcon = { Icon(LucideIcons.ShoppingBag, contentDescription = null, modifier = Modifier.size(15.dp)) },
                            label = { Text("Boutique") },
                            modifier = Modifier.testTag("mascot_boutique_tab")
                        )
                    }
                    2 -> {
                        FilterChip(
                            selected = selectedTab == 3,
                            onClick = { selectedTab = 3 },
                            leadingIcon = { Icon(LucideIcons.BookOpen, contentDescription = null, modifier = Modifier.size(15.dp)) },
                            label = { Text("Storybooks") },
                            modifier = Modifier.testTag("storybook_studio_tab")
                        )
                        FilterChip(
                            selected = selectedTab == 7,
                            onClick = { selectedTab = 7 },
                            leadingIcon = { Icon(LucideIcons.Palette, contentDescription = null, modifier = Modifier.size(15.dp)) },
                            label = { Text("Docs & Art") },
                            modifier = Modifier.testTag("docs_art_tab")
                        )
                    }
                    else -> {
                        FilterChip(
                            selected = selectedTab == 5,
                            onClick = { selectedTab = 5 },
                            leadingIcon = { Icon(LucideIcons.MessageCircle, contentDescription = null, modifier = Modifier.size(15.dp)) },
                            label = { Text("Buddy Chat") },
                            modifier = Modifier.testTag("buddy_chat_tab")
                        )
                        FilterChip(
                            selected = selectedTab == 8,
                            onClick = { selectedTab = 8 },
                            leadingIcon = { Icon(LucideIcons.Mic, contentDescription = null, modifier = Modifier.size(15.dp)) },
                            label = { Text("Voice Studio") },
                            modifier = Modifier.testTag("voice_studio_tab")
                        )
                    }
                }
            }

        AnimatedContent(
            targetState = selectedTab,
            transitionSpec = {
                if (motionPolicy.isReduced) {
                    fadeIn(tween(150)) togetherWith fadeOut(tween(150))
                } else {
                    val forward = targetState >= initialState
                    (slideInHorizontally(
                        animationSpec = MotionSprings.UiNavIntOffset,
                        initialOffsetX = { if (forward) it / 5 else -it / 5 }
                    ) + fadeIn(tween(220))) togetherWith
                        (slideOutHorizontally(
                            animationSpec = tween(180),
                            targetOffsetX = { if (forward) -it / 6 else it / 6 }
                        ) + fadeOut(tween(160)))
                }
            },
            modifier = Modifier.weight(1f).fillMaxWidth(),
            label = "studioSubtabTransition"
        ) { activeSubTab ->
            when (activeSubTab) {
            0 -> ProgressOverviewContent(
                profile = profile,
                habitLogs = habitLogs,
                achievements = achievements,
                streakState = streakState,
                mascotBondState = mascotBondState,
                starBalance = starRewardsState.starBalance,
                familyLeaderboard = familyLeaderboard,
                dreamEntries = dreamEntries,
                screenTime = screenTime,
                isWideTablet = isWideTablet,
                onBuyFreezeShield = onBuyFreezeShield,
                onClaimTrophy = onClaimTrophy,
                modifier = Modifier
                    .widthIn(max = maxContentWidth)
                    .fillMaxSize()
            )
            1 -> MascotStudioContent(
                mascot = mascot,
                mood = mascotMood,
                updateState = mascotUpdateState,
                mascotImageGenState = mascotImageGenState,
                starBalance = starRewardsState.starBalance,
                inventory = mascotInventory,
                bondState = mascotBondState,
                connectivityStatus = connectivityStatus,
                aiSculptState = aiSculptState,
                activeAi3dProp = activeAi3dProp,
                selected3dFinish = selected3dFinish,
                audioTranscribeState = audioTranscribeState,
                onPetMascot = onPetMascot,
                onFeedTreat = onFeedTreat,
                onSaveMascot = onSaveMascot,
                onRefreshUpdate = onRefreshMascotUpdate,
                onSelectAccessory = onBuyOrEquipAccessory,
                onSelectOutfit = onBuyOrEquipOutfit,
                onSelectPetPal = onBuyOrEquipPetPal,
                onSelectRoomEffect = onBuyOrEquipRoomEffect,
                onSelectDecor = onBuyOrEquipDecor,
                onSelectHabitat = onBuyOrEquipHabitat,
                onOpenBoutique = { selectedTab = 4 },
                onOpenCozyRoom = { selectedTab = 2 },
                onGenerateMascotFromImage = onGenerateMascotFromImage,
                onResetMascotImageGen = onResetMascotImageGen,
                onSelect3dFinish = onSelect3dFinish,
                onSculpt3dProp = onSculpt3dProp,
                onClearAi3dProp = onClearAi3dProp,
                onResetAiSculptState = onResetAiSculptState,
                onTranscribeAudio = onTranscribeAudio,
                onResetAudioTranscribe = onResetAudioTranscribe,
                modifier = Modifier
                    .widthIn(max = 640.dp)
                    .fillMaxSize()
            )
            2 -> CozyRoomDecoratorSection(
                mascot = mascot,
                mood = mascotMood,
                bondState = mascotBondState,
                starBalance = starRewardsState.starBalance,
                roomState = cozyRoomState,
                catalogItems = roomCatalogItems,
                isOnline = isOnline,
                isSyncingCatalog = isRoomCatalogSyncing,
                onPetMascot = onPetMascot,
                onBuyOrPlaceFurniture = onBuyOrPlaceFurniture,
                onMoveFurniture = onMoveFurniture,
                onBringFurnitureFront = onBringFurnitureFront,
                onFlipFurniture = onFlipFurniture,
                onStowFurniture = onStowFurniture,
                onChangeWallpaper = onChangeWallpaper,
                onSetRoomViewMode = onSetRoomViewMode,
                onTidyRoom = onTidyRoom,
                onSyncCatalog = onSyncRoomCatalog,
                modifier = Modifier
                    .widthIn(max = 640.dp)
                    .fillMaxSize()
            )
            3 -> StorybookStudioSection(
                childName = profile.childName,
                mascot = mascot,
                storybooks = storybooks,
                genState = storybookGenState,
                isOnline = isOnline,
                isStoryPlaying = isStorybookAudioPlaying,
                onCreateStorybook = onCreateStorybook,
                onFinishRemainingPages = onFinishRemainingStorybookPages,
                onRetryPage = onRetryStorybookPage,
                onCancelGeneration = onCancelStorybookGen,
                onResetGenState = onResetStorybookGen,
                onDeleteStorybook = onDeleteStorybook,
                onShareStorybookPdf = onShareStorybookPdf,
                onDownloadPdf = onDownloadStorybookPdf,
                onReadAloud = onReadStorybookAloud,
                onStopAloud = onStopStorybookAloud,
                connectivityStatus = connectivityStatus,
                audioTranscribeState = audioTranscribeState,
                onTranscribeAudio = onTranscribeAudio,
                onResetAudioTranscribe = onResetAudioTranscribe,
                modifier = Modifier
                    .widthIn(max = 640.dp)
                    .fillMaxSize()
            )
            8 -> LazyColumn(
                modifier = Modifier
                    .widthIn(max = 640.dp)
                    .fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    VoiceStudioCard(
                        voicePrefs = voicePrefs,
                        voiceCheerEnabled = voiceCheerEnabled,
                        onToggleVoiceCheer = onToggleVoiceCheer,
                        onSelectPersona = onSelectVoicePersona,
                        onPreviewPersona = onPreviewVoicePersona,
                        onTogglePreferCustom = onTogglePreferCustomVoice,
                        onCreateVoiceTarget = onCreateVoiceTarget,
                        onSaveCustomClip = onSaveCustomVoiceClip,
                        onPlayCustomClip = onPlayCustomVoiceClip,
                        onDeleteCustomClip = onDeleteCustomVoiceClip
                    )
                }
            }
            4 -> MascotBoutiqueContent(
                mascot = mascot,
                mood = mascotMood,
                starBalance = starRewardsState.starBalance,
                inventory = mascotInventory,
                onBuyOrEquipAccessory = onBuyOrEquipAccessory,
                onBuyOrEquipOutfit = onBuyOrEquipOutfit,
                onBuyOrEquipPetPal = onBuyOrEquipPetPal,
                onBuyOrEquipRoomEffect = onBuyOrEquipRoomEffect,
                onBuyOrEquipDecor = onBuyOrEquipDecor,
                onBuyOrEquipHabitat = onBuyOrEquipHabitat,
                modifier = Modifier
                    .widthIn(max = 640.dp)
                    .fillMaxSize()
            )
            5 -> BuddyChatContent(
                childName = profile.childName,
                messages = chatMessages,
                isSending = isChatSending,
                errorMessage = chatError,
                liveVoiceState = liveVoiceState,
                isOnline = isOnline,
                connectivityStatus = connectivityStatus,
                audioTranscribeState = audioTranscribeState,
                onSend = onSendChatWithSearch,
                onTranscribeAudio = onTranscribeAudio,
                onResetAudioTranscribe = onResetAudioTranscribe,
                onSpeakReply = onSpeakReply,
                onStartLiveVoice = onStartLiveVoice,
                onStopLiveVoice = onStopLiveVoice,
                onDismissLiveVoiceError = onDismissLiveVoiceError,
                modifier = Modifier
                    .widthIn(max = 640.dp)
                    .fillMaxSize()
            )
            7 -> HomeworkAndArtStudioSection(
                childName = profile.childName,
                connectivityStatus = connectivityStatus,
                artworkStudioState = artworkStudioState,
                docHelperState = docHelperState,
                audioTranscribeState = audioTranscribeState,
                onGenerateOrEditArtwork = onGenerateOrEditArtwork,
                onResetArtworkStudio = onResetArtworkStudio,
                onShareArtwork = onShareArtwork,
                onApplyArtworkAsMascot = onApplyArtworkAsMascot,
                onAnalyzeDocument = onAnalyzeDocument,
                onResetDocHelper = onResetDocHelper,
                onSpeakReply = onSpeakReply,
                onTranscribeAudio = onTranscribeAudio,
                onResetAudioTranscribe = onResetAudioTranscribe,
                modifier = Modifier
                    .widthIn(max = 640.dp)
                    .fillMaxSize()
            )
            else -> RewardsShopContent(
                starState = starRewardsState,
                streakState = streakState,
                onBuyFreezeShield = onBuyFreezeShield,
                onOpenBoutique = { selectedTab = 4 },
                onRedeemWithPin = onRedeemRewardWithPin,
                modifier = Modifier
                    .widthIn(max = 640.dp)
                    .fillMaxSize()
            )
            }
        }
    }
    }
}

@Composable
private fun ProgressOverviewContent(
    profile: UserProfile,
    habitLogs: List<DailyHabitLog>,
    achievements: List<AchievementBadge>,
    streakState: StreakState,
    mascotBondState: MascotBondState,
    starBalance: Int,
    familyLeaderboard: List<FamilyLeaderboardEntry>,
    dreamEntries: List<DreamCheckInEntry>,
    screenTime: DailyScreenTimeState = DailyScreenTimeState(),
    isWideTablet: Boolean = false,
    onBuyFreezeShield: () -> Unit,
    onClaimTrophy: (AchievementBadge) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalWellnessPalette.current
    val totalWater = habitLogs.sumOf { it.waterCompletedCount }
    val totalMovement = habitLogs.sumOf { it.movementCount }
    val totalMorning = habitLogs.count { it.morningRoutineDone }
    val totalBedtime = habitLogs.count { it.bedtimeRoutineDone }
    val todayKey = remember { LifeBuddyRepository.todayDateKey() }

    if (isWideTablet) {
        Row(
            modifier = modifier.padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    StreakAndShieldBanner(
                        streakState = streakState,
                        starBalance = starBalance,
                        onBuyShieldClick = onBuyFreezeShield
                    )
                }
                item {
                    WeeklyStickerCalendarCard(habitLogs = habitLogs)
                }
                item {
                    InteractiveWellnessChartCard(
                        logs = habitLogs,
                        screenTime = screenTime,
                        todayKey = todayKey
                    )
                }
            }
            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    Card(
                        shape = RoundedCornerShape(24.dp),
                        colors = CardDefaults.cardColors(containerColor = palette.heroStart.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(LucideIcons.Heart, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                                Text("Positive Habit Summary", style = MaterialTheme.typography.titleLarge)
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                StatBadgeBox(LucideIcons.Droplet, "$totalWater", "Water", Modifier.weight(1f))
                                StatBadgeBox(LucideIcons.Sun, "$totalMorning", "Mornings", Modifier.weight(1f))
                                StatBadgeBox(LucideIcons.Activity, "$totalMovement", "Moves", Modifier.weight(1f))
                                StatBadgeBox(LucideIcons.Moon, "$totalBedtime", "Bedtimes", Modifier.weight(1f))
                            }
                        }
                    }
                }
                if (familyLeaderboard.isNotEmpty()) {
                    item { FamilyLeaderboardCard(entries = familyLeaderboard) }
                }
                item { DreamJournalHistoryCard(entries = dreamEntries) }
                item {
                    TrophyShelfGridCard(
                        achievements = achievements,
                        habitLogs = habitLogs,
                        bondState = mascotBondState,
                        onClaimTrophy = onClaimTrophy
                    )
                }
            }
        }
    } else {
        LazyColumn(
            modifier = modifier,
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                StreakAndShieldBanner(
                    streakState = streakState,
                    starBalance = starBalance,
                    onBuyShieldClick = onBuyFreezeShield
                )
            }
            item {
                WeeklyStickerCalendarCard(habitLogs = habitLogs)
            }
            item {
                Card(
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = palette.heroStart.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(LucideIcons.Heart, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                            Text("Positive Habit Summary", style = MaterialTheme.typography.titleLarge)
                        }
                        Text(
                            text = "Every healthy step counts—never worry if you miss a day!",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            StatBadgeBox(LucideIcons.Droplet, "$totalWater", "Water", Modifier.weight(1f))
                            StatBadgeBox(LucideIcons.Sun, "$totalMorning", "Mornings", Modifier.weight(1f))
                            StatBadgeBox(LucideIcons.Activity, "$totalMovement", "Moves", Modifier.weight(1f))
                            StatBadgeBox(LucideIcons.Moon, "$totalBedtime", "Bedtimes", Modifier.weight(1f))
                        }
                    }
                }
            }

            item {
                InteractiveWellnessChartCard(
                    logs = habitLogs,
                    screenTime = screenTime,
                    todayKey = todayKey
                )
            }

            if (profile.familyRewardText.isNotBlank()) {
                item {
                    Card(
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = palette.sunSoft),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(LucideIcons.Gift, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(28.dp))
                            Column {
                                Text("Family Goal Reward (${profile.weeklyGoalDays} days)", style = MaterialTheme.typography.titleMedium)
                                Text(profile.familyRewardText, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }
            }

            if (familyLeaderboard.isNotEmpty()) {
                item {
                    FamilyLeaderboardCard(entries = familyLeaderboard)
                }
            }

            item {
                DreamJournalHistoryCard(entries = dreamEntries)
            }

            item {
                TrophyShelfGridCard(
                    achievements = achievements,
                    habitLogs = habitLogs,
                    bondState = mascotBondState,
                    onClaimTrophy = onClaimTrophy
                )
            }
        }
    }
}

@Composable
private fun StatBadgeBox(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    value: String,
    label: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Icon(icon, contentDescription = label, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
            Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun BuddyChatContent(
    childName: String,
    messages: List<BuddyChatMessage>,
    isSending: Boolean,
    errorMessage: String?,
    liveVoiceState: LiveVoiceState,
    isOnline: Boolean,
    connectivityStatus: ConnectivityStatus,
    audioTranscribeState: AudioTranscribeUiState,
    onSend: (String, Boolean) -> Unit,
    onTranscribeAudio: (String, AudioTranscribeTarget) -> Unit,
    onResetAudioTranscribe: () -> Unit,
    onSpeakReply: (String) -> Unit,
    onStartLiveVoice: () -> Unit,
    onStopLiveVoice: () -> Unit,
    onDismissLiveVoiceError: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val palette = LocalWellnessPalette.current
    var draft by remember { mutableStateOf("") }
    var useLiveFacts by remember { mutableStateOf(false) }
    var micPermissionNotice by remember { mutableStateOf<String?>(null) }
    val listState = rememberLazyListState()
    val starterPrompts = listOf(
        "Give me a 1-minute stretch! 🙆",
        "Tell me a calm bedtime story 🌙",
        "Why does drinking water help? 💧",
        "Fun fact about sea otters 🌐"
    )

    LaunchedEffect(audioTranscribeState) {
        if (audioTranscribeState is AudioTranscribeUiState.Success &&
            audioTranscribeState.target == AudioTranscribeTarget.CHAT
        ) {
            draft = if (draft.isBlank()) {
                audioTranscribeState.transcript
            } else {
                "${draft.trim()} ${audioTranscribeState.transcript}"
            }
            onResetAudioTranscribe()
        }
    }

    DisposableEffect(Unit) {
        onDispose { onStopLiveVoice() }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            micPermissionNotice = null
            onStartLiveVoice()
        } else {
            micPermissionNotice = "Microphone permission is needed to talk live with LifeBuddy! 🎙️"
        }
    }

    val onVoiceToggleClick = {
        if (liveVoiceState is LiveVoiceState.Active || liveVoiceState is LiveVoiceState.Connecting) {
            onStopLiveVoice()
        } else {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED
            if (granted) {
                micPermissionNotice = null
                onStartLiveVoice()
            } else {
                micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            }
        }
    }

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size - 1)
        }
    }

    Column(modifier = modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_wellness_buddy),
                    contentDescription = "LifeBuddy AI Mascot",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isOnline) "LifeBuddy Wellness Chat" else "LifeBuddy Offline Chat",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = if (isOnline) {
                            "Friendly text & Live Voice buddy for $childName"
                        } else {
                            "Offline Text & Device Voice Buddy ready for $childName"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                val isVoiceOn = liveVoiceState is LiveVoiceState.Active || liveVoiceState is LiveVoiceState.Connecting
                FilledTonalButton(
                    onClick = onVoiceToggleClick,
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = if (isVoiceOn) {
                            MaterialTheme.colorScheme.errorContainer
                        } else {
                            MaterialTheme.colorScheme.primaryContainer
                        }
                    ),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("buddy_live_voice_button")
                ) {
                    Icon(
                        imageVector = if (isVoiceOn) LucideIcons.Square else LucideIcons.Mic,
                        contentDescription = if (isVoiceOn) "Stop Live Voice" else "Start Live Voice",
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(if (isVoiceOn) "End" else "Voice")
                }
            }
        }

        AnimatedVisibility(visible = liveVoiceState !is LiveVoiceState.Idle || !micPermissionNotice.isNullOrBlank()) {
            Spacer(Modifier.height(8.dp))
            when {
                !micPermissionNotice.isNullOrBlank() -> {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = palette.sunSoft,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp)
                    ) {
                        Text(
                            text = micPermissionNotice!!,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
                liveVoiceState is LiveVoiceState.Connecting -> {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = palette.waterSoft,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp)
                            .testTag("buddy_live_voice_banner")
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            BuddyLoadingVisual(
                                kind = BuddyLoadingKind.VOICE_WAVE,
                                label = "Connecting Voice Buddy...",
                                compact = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedButton(onClick = onStopLiveVoice) {
                                Text("Cancel")
                            }
                        }
                    }
                }
                liveVoiceState is LiveVoiceState.Active -> {
                    val pulseTransition = rememberInfiniteTransition(label = "voicePulse")
                    val pulseAlpha by pulseTransition.animateFloat(
                        initialValue = 0.45f,
                        targetValue = 1f,
                        animationSpec = infiniteRepeatable(tween(700), RepeatMode.Reverse),
                        label = "pulseAlpha"
                    )
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp)
                            .testTag("buddy_live_voice_banner")
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = LucideIcons.Activity,
                                        contentDescription = "Live Voice Active",
                                        tint = MaterialTheme.colorScheme.primary.copy(alpha = pulseAlpha)
                                    )
                                    Text(
                                        text = if (liveVoiceState.isOfflineMode) {
                                            "Offline Voice Buddy Active"
                                        } else {
                                            "Live Voice Active"
                                        },
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                OutlinedButton(
                                    onClick = onStopLiveVoice,
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("buddy_stop_live_voice_button")
                                ) {
                                    Text("End Voice")
                                }
                            }
                            if (liveVoiceState.userTranscript.isNotBlank()) {
                                Text(
                                    text = "You: ${liveVoiceState.userTranscript}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                            if (liveVoiceState.buddyTranscript.isNotBlank()) {
                                Text(
                                    text = "LifeBuddy: ${liveVoiceState.buddyTranscript}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                    }
                }
                liveVoiceState is LiveVoiceState.Error -> {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.errorContainer,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = liveVoiceState.message,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedButton(onClick = onDismissLiveVoiceError) {
                                Text("OK")
                            }
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FilterChip(
                selected = useLiveFacts,
                onClick = { useLiveFacts = !useLiveFacts },
                leadingIcon = {
                    Icon(LucideIcons.Globe, contentDescription = null, modifier = Modifier.size(16.dp))
                },
                label = { Text("Live Facts (Search)") },
                modifier = Modifier.testTag("buddy_chat_live_facts_chip")
            )
            if (useLiveFacts) {
                Text(
                    text = "Safe Search On",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(starterPrompts) { prompt ->
                SuggestionChip(
                    onClick = {
                        if (!isSending) {
                            val searchHint = useLiveFacts || prompt.contains("sea otters", ignoreCase = true)
                            onSend(prompt, searchHint)
                        }
                    },
                    label = { Text(prompt) }
                )
            }
        }

        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(messages, key = { it.id }) { msg ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = if (msg.fromUser) Arrangement.End else Arrangement.Start
                ) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = if (msg.fromUser) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.surface
                        },
                        tonalElevation = 1.dp,
                        modifier = Modifier.widthIn(max = 310.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = msg.text.ifBlank { "..." },
                                style = MaterialTheme.typography.bodyLarge,
                                color = if (msg.fromUser) {
                                    MaterialTheme.colorScheme.onPrimary
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                }
                            )
                            if (!msg.fromUser && !msg.isStreaming &&
                                (msg.sources.isNotEmpty() || !msg.searchEntryHtml.isNullOrBlank())
                            ) {
                                GroundingSourcesRow(sources = msg.sources)
                            }
                            if (!msg.fromUser && !msg.isStreaming && msg.text.isNotBlank()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (msg.sourceLabel.isNotBlank()) {
                                        Surface(
                                            shape = RoundedCornerShape(50),
                                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
                                        ) {
                                            Text(
                                                text = msg.sourceLabel,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier
                                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                                                    .testTag("buddy_chat_source_badge")
                                            )
                                        }
                                    } else {
                                        Spacer(Modifier.width(1.dp))
                                    }
                                    OutlinedButton(
                                        onClick = { onSpeakReply(msg.text) },
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                                        modifier = Modifier.height(34.dp)
                                    ) {
                                        Icon(
                                            imageVector = LucideIcons.Volume2,
                                            contentDescription = "Read reply aloud",
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text("Listen", style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (!errorMessage.isNullOrBlank()) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.errorContainer,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp)
            ) {
                Text(
                    text = errorMessage,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(10.dp)
                )
            }
        }

        if (audioTranscribeState is AudioTranscribeUiState.Error &&
            audioTranscribeState.target == AudioTranscribeTarget.CHAT
        ) {
            Text(
                text = audioTranscribeState.message,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.labelMedium,
                modifier = Modifier.padding(bottom = 6.dp)
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = draft,
                onValueChange = { draft = it },
                placeholder = {
                    Text(
                        if (useLiveFacts) "Ask for a live kid-safe fact..."
                        else "Ask LifeBuddy anything healthy..."
                    )
                },
                singleLine = true,
                modifier = Modifier
                    .weight(1f)
                    .testTag("buddy_chat_input")
            )
            VoiceTranscribeMicButton(
                target = AudioTranscribeTarget.CHAT,
                isCloudAllowed = true,
                audioTranscribeState = audioTranscribeState,
                onRecordedAudio = onTranscribeAudio,
                modifier = Modifier.testTag("buddy_chat_voice_mic")
            )
            FilledIconButton(
                onClick = {
                    val toSend = draft
                    draft = ""
                    onSend(toSend, useLiveFacts)
                },
                enabled = !isSending && draft.isNotBlank(),
                modifier = Modifier
                    .size(52.dp)
                    .testTag("buddy_chat_send")
            ) {
                if (isChatSendingOrLoading(isSending)) {
                    BuddyInlineLoadingSpinner(
                        tint = MaterialTheme.colorScheme.onPrimary,
                        size = 20.dp
                    )
                } else {
                    Icon(LucideIcons.Send, contentDescription = "Send message")
                }
            }
        }
    }
}

private fun isChatSendingOrLoading(sending: Boolean): Boolean = sending
