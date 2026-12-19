package com.example.ui.screens

import android.view.HapticFeedbackConstants
import android.view.KeyEvent as AndroidKeyEvent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoMode
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.GroupAdd
import androidx.compose.material.icons.rounded.Leaderboard
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Publish
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.engine.StudioGLView
import com.example.engine.StudioSceneState
import com.example.engine.StudioStation
import com.example.model.CreatorProfile
import com.example.model.FloatingPopup
import com.example.model.GameConfig
import com.example.model.PopupColor
import com.example.model.UiState
import com.example.model.VideoCategory
import com.example.ui.auth.signOutFromApp
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.RedDiamond
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioCard
import com.example.ui.theme.StudioCardElevated
import com.example.ui.theme.StudioDeep
import com.example.ui.theme.StudioVoid
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TrophyGold
import com.example.ui.theme.ViralMagenta
import com.example.viewmodel.GameViewModel
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

private enum class ActivePanel { NONE, UPGRADES, QUESTS, LEADERBOARD, PROFILE }

@Composable
fun GameScreen(
    viewModel: GameViewModel
) {
    val context = LocalContext.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }
    val focusRequester = remember { FocusRequester() }

    val loadState by viewModel.loadState.collectAsStateWithLifecycle()
    val profile by viewModel.profile.collectAsStateWithLifecycle()
    val trending by viewModel.trendingTopic.collectAsStateWithLifecycle()
    val nowMs by viewModel.nowMs.collectAsStateWithLifecycle()
    val popups by viewModel.popups.collectAsStateWithLifecycle()
    val toast by viewModel.statusToast.collectAsStateWithLifecycle()
    val pulseMs by viewModel.pulseTimestampMs.collectAsStateWithLifecycle()
    val sponsor by viewModel.sponsorChallenge.collectAsStateWithLifecycle()
    val visitingStudio by viewModel.visitingStudio.collectAsStateWithLifecycle()
    val visitingLiked by viewModel.visitingLiked.collectAsStateWithLifecycle()

    val topSubs by viewModel.topSubscribers.collectAsStateWithLifecycle()
    val topCash by viewModel.topCash.collectAsStateWithLifecycle()
    val announcements by viewModel.announcements.collectAsStateWithLifecycle()

    var activePanel by remember { mutableStateOf(ActivePanel.NONE) }
    var recordScaleBump by remember { mutableStateOf(false) }

    // Walkable 3D player input state (keyboard WASD/Arrows + virtual keycap pad)
    var moveUp by remember { mutableStateOf(false) }
    var moveDown by remember { mutableStateOf(false) }
    var moveLeft by remember { mutableStateOf(false) }
    var moveRight by remember { mutableStateOf(false) }
    var sprintHeld by remember { mutableStateOf(false) }
    var jumpTrigger by remember { mutableIntStateOf(0) }
    var nearestStation by remember { mutableStateOf(StudioStation.NONE) }

    val moveX = (if (moveRight) 1f else 0f) - (if (moveLeft) 1f else 0f)
    val moveZ = (if (moveDown) 1f else 0f) - (if (moveUp) 1f else 0f)

    LaunchedEffect(pulseMs) {
        if (pulseMs > 0L) {
            recordScaleBump = true
            delay(90L)
            recordScaleBump = false
        }
    }

    LaunchedEffect(loadState, activePanel) {
        if (loadState is UiState.Success && activePanel != ActivePanel.PROFILE) {
            runCatching { focusRequester.requestFocus() }
        }
    }

    val currentProfile = profile
    if (loadState is UiState.Loading || currentProfile == null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(StudioVoid),
            contentAlignment = Alignment.Center
        ) {
            if (loadState is UiState.Error) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(24.dp)) {
                    Text((loadState as UiState.Error).message, color = TextPrimary, style = MaterialTheme.typography.bodyLarge)
                    Spacer(Modifier.height(14.dp))
                    Button(
                        onClick = { viewModel.initializeProfile() },
                        colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = StudioVoid)
                    ) {
                        Text("Retry Loading Studio")
                    }
                }
            } else {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(color = NeonCyan)
                    Spacer(Modifier.height(12.dp))
                    Text("Loading 3D PC Studio...", color = TextSecondary, style = MaterialTheme.typography.bodyLarge)
                }
            }
        }
        return
    }

    if (activePanel != ActivePanel.NONE) {
        BackHandler { activePanel = ActivePanel.NONE }
    } else if (visitingStudio != null) {
        BackHandler { viewModel.closeVisitedStudio() }
    }

    val isVisiting = visitingStudio != null
    val displayProfile = visitingStudio ?: currentProfile
    val myColor = GameConfig.AVATAR_PALETTES.getOrElse(currentProfile.avatarColorIndex) { GameConfig.AVATAR_PALETTES[0] }.first
    val displayColor = GameConfig.AVATAR_PALETTES.getOrElse(displayProfile.avatarColorIndex) { GameConfig.AVATAR_PALETTES[0] }.first

    val sceneState = remember(displayProfile, isVisiting, trending, nowMs, pulseMs, myColor, displayColor) {
        StudioSceneState(
            studioTier = displayProfile.studioTier,
            cameraLevel = displayProfile.cameraLevel,
            micLevel = displayProfile.micLevel,
            pcLevel = displayProfile.pcLevel,
            lightingLevel = displayProfile.lightingLevel,
            aiEditors = displayProfile.aiEditors,
            subscribers = displayProfile.subscribers,
            avatarColorHex = displayColor,
            diamondCrownUnlocked = displayProfile.diamondCrownUnlocked,
            isVisiting = isVisiting,
            visitorAvatarColorHex = myColor,
            trendingActive = currentProfile.trendingEventUntilMs > nowMs || currentProfile.viralBoostUntilMs > nowMs,
            pulseTimestampMs = pulseMs
        )
    }

    val nextQuest = remember(currentProfile) { viewModel.nextStoryQuest(currentProfile) }
    val claimableCount = remember(currentProfile, sponsor.completed) {
        GameConfig.STORY_QUESTS.count { it.id !in currentProfile.claimedQuests && it.progressOf(currentProfile, sponsor.completed) >= it.targetValue } +
            GameConfig.DAILY_QUESTS.count { it.id !in currentProfile.dailyClaimed && it.progressOf(currentProfile) >= it.targetValue }
    }
    val viralSecondsLeft = ((currentProfile.viralBoostUntilMs - nowMs) / 1000L).toInt().coerceAtLeast(0)
    val globalTrendSecondsLeft = ((currentProfile.trendingEventUntilMs - nowMs) / 1000L).toInt().coerceAtLeast(0)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(StudioVoid)
            .focusRequester(focusRequester)
            .focusable()
            .onPreviewKeyEvent { keyEvent ->
                // Let text fields keep typing normally when Profile drawer is open
                if (activePanel == ActivePanel.PROFILE &&
                    keyEvent.nativeKeyEvent.keyCode != AndroidKeyEvent.KEYCODE_ESCAPE
                ) {
                    return@onPreviewKeyEvent false
                }
                val action = keyEvent.nativeKeyEvent.action
                val code = keyEvent.nativeKeyEvent.keyCode
                val isDown = action == AndroidKeyEvent.ACTION_DOWN
                val isUp = action == AndroidKeyEvent.ACTION_UP

                if (isDown || isUp) {
                    when (code) {
                        AndroidKeyEvent.KEYCODE_W, AndroidKeyEvent.KEYCODE_DPAD_UP -> {
                            moveUp = isDown; return@onPreviewKeyEvent true
                        }
                        AndroidKeyEvent.KEYCODE_S, AndroidKeyEvent.KEYCODE_DPAD_DOWN -> {
                            moveDown = isDown; return@onPreviewKeyEvent true
                        }
                        AndroidKeyEvent.KEYCODE_A, AndroidKeyEvent.KEYCODE_DPAD_LEFT -> {
                            moveLeft = isDown; return@onPreviewKeyEvent true
                        }
                        AndroidKeyEvent.KEYCODE_D, AndroidKeyEvent.KEYCODE_DPAD_RIGHT -> {
                            moveRight = isDown; return@onPreviewKeyEvent true
                        }
                        AndroidKeyEvent.KEYCODE_SHIFT_LEFT, AndroidKeyEvent.KEYCODE_SHIFT_RIGHT -> {
                            sprintHeld = isDown; return@onPreviewKeyEvent true
                        }
                    }
                }
                if (isDown && keyEvent.nativeKeyEvent.repeatCount == 0) {
                    when (code) {
                        AndroidKeyEvent.KEYCODE_SPACE -> {
                            jumpTrigger++; return@onPreviewKeyEvent true
                        }
                        AndroidKeyEvent.KEYCODE_R -> {
                            if (!isVisiting) viewModel.onRecordTap()
                            return@onPreviewKeyEvent true
                        }
                        AndroidKeyEvent.KEYCODE_E, AndroidKeyEvent.KEYCODE_ENTER -> {
                            if (!isVisiting) viewModel.onEditAndUploadTap()
                            return@onPreviewKeyEvent true
                        }
                        AndroidKeyEvent.KEYCODE_1 -> {
                            if (!isVisiting) viewModel.selectCategory(VideoCategory.GAMING); return@onPreviewKeyEvent true
                        }
                        AndroidKeyEvent.KEYCODE_2 -> {
                            if (!isVisiting) viewModel.selectCategory(VideoCategory.VLOGS); return@onPreviewKeyEvent true
                        }
                        AndroidKeyEvent.KEYCODE_3 -> {
                            if (!isVisiting) viewModel.selectCategory(VideoCategory.CHALLENGES); return@onPreviewKeyEvent true
                        }
                        AndroidKeyEvent.KEYCODE_4 -> {
                            if (!isVisiting) viewModel.selectCategory(VideoCategory.TECH); return@onPreviewKeyEvent true
                        }
                        AndroidKeyEvent.KEYCODE_Z -> {
                            if (!isVisiting) viewModel.toggleAutoRecord(); return@onPreviewKeyEvent true
                        }
                        AndroidKeyEvent.KEYCODE_X -> {
                            if (!isVisiting) viewModel.toggleAutoEdit(); return@onPreviewKeyEvent true
                        }
                        AndroidKeyEvent.KEYCODE_U -> {
                            activePanel = if (activePanel == ActivePanel.UPGRADES) ActivePanel.NONE else ActivePanel.UPGRADES
                            return@onPreviewKeyEvent true
                        }
                        AndroidKeyEvent.KEYCODE_Q -> {
                            activePanel = if (activePanel == ActivePanel.QUESTS) ActivePanel.NONE else ActivePanel.QUESTS
                            return@onPreviewKeyEvent true
                        }
                        AndroidKeyEvent.KEYCODE_L -> {
                            activePanel = if (activePanel == ActivePanel.LEADERBOARD) ActivePanel.NONE else ActivePanel.LEADERBOARD
                            return@onPreviewKeyEvent true
                        }
                        AndroidKeyEvent.KEYCODE_P -> {
                            activePanel = if (activePanel == ActivePanel.PROFILE) ActivePanel.NONE else ActivePanel.PROFILE
                            return@onPreviewKeyEvent true
                        }
                        AndroidKeyEvent.KEYCODE_ESCAPE -> {
                            if (activePanel != ActivePanel.NONE) activePanel = ActivePanel.NONE
                            else if (visitingStudio != null) viewModel.closeVisitedStudio()
                            return@onPreviewKeyEvent true
                        }
                    }
                }
                false
            }
    ) {
        // FULL-BLEED 3D OPENGL STUDIO VIEWPORT WITH WALKABLE PLAYER
        StudioGLView(
            sceneState = sceneState,
            moveX = moveX,
            moveZ = moveZ,
            sprint = sprintHeld,
            jumpTrigger = jumpTrigger,
            onStationChanged = { nearestStation = it },
            modifier = Modifier.fillMaxSize(),
            onStudioTapped = {
                runCatching { focusRequester.requestFocus() }
                if (!isVisiting) {
                    view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                    viewModel.onRecordTap()
                }
            }
        )

        // Subtle PC HUD edge vignettes
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(84.dp)
                .align(Alignment.TopCenter)
                .background(Brush.verticalGradient(listOf(StudioVoid.copy(alpha = 0.85f), Color.Transparent)))
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(110.dp)
                .align(Alignment.BottomCenter)
                .background(Brush.verticalGradient(listOf(Color.Transparent, StudioVoid.copy(alpha = 0.90f))))
        )

        // Floating Tap Popups over the 3D scene
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = 74.dp, bottom = 100.dp)
        ) {
            val maxW = constraints.maxWidth
            popups.forEachIndexed { idx, pop ->
                key(pop.id) {
                    FloatingPopupBadge(
                        popup = pop,
                        xPx = (pop.xFraction * maxW).roundToInt() - 70,
                        yOffset = (-idx * 34)
                    )
                }
            }
        }

        // --- TOP FULL-WIDTH PC STATUS BAR ---
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Core counters: Subscribers & Cash
            PcMetricChip(Icons.Rounded.PlayArrow, GameConfig.formatCompact(displayProfile.subscribers), TrophyGold, if (isVisiting) "HOST" else "SUBS")
            PcMetricChip(Icons.Rounded.EmojiEvents, GameConfig.formatCash(displayProfile.cash), NeonEmerald, if (isVisiting) "HOST" else "CASH")

            // Trending 3x Topic pill
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = StudioCard.copy(alpha = 0.9f),
                modifier = Modifier.border(1.dp, ViralMagenta.copy(alpha = 0.7f), RoundedCornerShape(10.dp))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.LocalFireDepartment, contentDescription = null, tint = ViralMagenta, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "3x ${trending.first.shortLabel.uppercase()} ${GameConfig.formatTimer(trending.second)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextPrimary
                    )
                }
            }

            if (viralSecondsLeft > 0 || globalTrendSecondsLeft > 0) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = TrophyGold.copy(alpha = 0.24f),
                    modifier = Modifier.border(1.dp, TrophyGold, RoundedCornerShape(10.dp))
                ) {
                    Text(
                        text = if (globalTrendSecondsLeft > 0) "TREND #1 ${GameConfig.formatTimer(globalTrendSecondsLeft)}"
                        else "2x ${GameConfig.formatTimer(viralSecondsLeft)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = TrophyGold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp)
                    )
                }
            }

            Spacer(Modifier.weight(1f))

            if (!isVisiting) {
                PcTabButton(Icons.Rounded.ShoppingBag, "Shop", "U", NeonEmerald, activePanel == ActivePanel.UPGRADES, "nav_upgrades") {
                    activePanel = if (activePanel == ActivePanel.UPGRADES) ActivePanel.NONE else ActivePanel.UPGRADES
                }
                PcTabButton(
                    Icons.Rounded.EmojiEvents,
                    if (claimableCount > 0) "Quests ($claimableCount)" else "Quests",
                    "Q",
                    TrophyGold,
                    activePanel == ActivePanel.QUESTS,
                    "nav_quests"
                ) {
                    activePanel = if (activePanel == ActivePanel.QUESTS) ActivePanel.NONE else ActivePanel.QUESTS
                }
                PcTabButton(Icons.Rounded.Leaderboard, "Ranks", "L", NeonCyan, activePanel == ActivePanel.LEADERBOARD, "nav_leaderboard") {
                    activePanel = if (activePanel == ActivePanel.LEADERBOARD) ActivePanel.NONE else ActivePanel.LEADERBOARD
                }
                PcTabButton(Icons.Rounded.Person, "Studio", "P", ViralMagenta, activePanel == ActivePanel.PROFILE, "nav_profile") {
                    activePanel = if (activePanel == ActivePanel.PROFILE) ActivePanel.NONE else ActivePanel.PROFILE
                }
            }
        }

        // --- LEFT FLOATING PC QUEST TRACKER & STATION PROMPT ---
        if (!isVisiting) {
            Column(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .statusBarsPadding()
                    .padding(start = 12.dp, top = 58.dp)
                    .widthIn(max = 228.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val q = nextQuest
                val prog = q?.progressOf(currentProfile, sponsor.completed) ?: 1L
                val tgt = q?.targetValue ?: 1L
                val frac = (prog.toFloat() / tgt.coerceAtLeast(1L).toFloat()).coerceIn(0f, 1f)
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = StudioCard.copy(alpha = 0.88f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, if (claimableCount > 0) TrophyGold else NeonCyan.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { activePanel = ActivePanel.QUESTS }
                        .testTag("top_quest_pill")
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (claimableCount > 0) "CLAIM ($claimableCount)!" else "ACTIVE QUEST [Q]",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (claimableCount > 0) TrophyGold else NeonCyan
                            )
                            Text(
                                text = "${GameConfig.formatCompact(prog)}/${GameConfig.formatCompact(tgt)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary
                            )
                        }
                        Text(
                            text = q?.title ?: "1 Billion Legend!",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        LinearProgressIndicator(
                            progress = { frac },
                            color = if (claimableCount > 0) TrophyGold else NeonCyan,
                            trackColor = StudioCardElevated,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(50.dp))
                        )
                    }
                }

                // Dynamic Proximity Station Prompt when player walks near Camera / Desk / Wall
                AnimatedVisibility(visible = nearestStation != StudioStation.NONE, enter = fadeIn(), exit = fadeOut()) {
                    val (label, accent, onAction) = when (nearestStation) {
                        StudioStation.CAMERA -> Triple("Camera Pad · Press [R] Record", NeonCyan) { viewModel.onRecordTap() }
                        StudioStation.DESK -> Triple("Edit Desk · Press [E] Upload", NeonEmerald) { viewModel.onEditAndUploadTap() }
                        StudioStation.TROPHIES -> Triple("Play Buttons · Press [P] View", TrophyGold) { activePanel = ActivePanel.PROFILE }
                        StudioStation.NONE -> Triple("", NeonCyan) {}
                    }
                    if (label.isNotEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = StudioVoid.copy(alpha = 0.9f),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .border(1.5.dp, accent, RoundedCornerShape(12.dp))
                                .clip(RoundedCornerShape(12.dp))
                                .clickable(onClick = onAction)
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall,
                                color = accent,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                            )
                        }
                    }
                }

                if (sponsor.active) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = ViralMagenta.copy(alpha = 0.9f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.Timer, contentDescription = null, tint = TextPrimary, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(
                                "${GameConfig.formatCompact(sponsor.viewsEarned)}/500K · ${GameConfig.formatTimer(sponsor.remainingSeconds)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextPrimary
                            )
                        }
                    }
                }

                AnimatedVisibility(visible = toast != null, enter = fadeIn(), exit = fadeOut()) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = StudioCardElevated.copy(alpha = 0.95f),
                        modifier = Modifier.border(1.dp, NeonCyan.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
                    ) {
                        Text(
                            text = toast ?: "",
                            style = MaterialTheme.typography.labelSmall,
                            color = NeonCyan,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                        )
                    }
                }
            }
        }

        // --- BOTTOM-LEFT INTERACTIVE WASD PLAYER PAD + JUMP ---
        WasdPadOverlay(
            wPressed = moveUp,
            aPressed = moveLeft,
            sPressed = moveDown,
            dPressed = moveRight,
            onUp = { moveUp = it },
            onLeft = { moveLeft = it },
            onDown = { moveDown = it },
            onRight = { moveRight = it },
            onJump = { jumpTrigger++ },
            modifier = Modifier
                .align(Alignment.BottomStart)
                .navigationBarsPadding()
                .padding(start = 12.dp, bottom = 10.dp)
        )

        // --- BOTTOM-CENTER PC HOTBAR (OR Visiting Studio Collab Bar) ---
        if (isVisiting) {
            VisitingControlsDeck(
                host = displayProfile,
                liked = visitingLiked,
                onBack = { viewModel.closeVisitedStudio() },
                onLike = { viewModel.likeVisitedStudio() },
                onCollab = { viewModel.recordCollabAtVisitedStudio() },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .widthIn(max = 540.dp)
            )
        } else {
            val recScale by animateFloatAsState(
                targetValue = if (recordScaleBump) 0.94f else 1f,
                animationSpec = spring(dampingRatio = 0.45f, stiffness = 450f),
                label = "recScale"
            )
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    VideoCategory.entries.forEachIndexed { idx, cat ->
                        val selected = currentProfile.categoryEnum == cat
                        val isTrend = trending.first == cat
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = when {
                                selected -> NeonCyan
                                isTrend -> ViralMagenta.copy(alpha = 0.35f)
                                else -> StudioCard.copy(alpha = 0.9f)
                            },
                            modifier = Modifier
                                .height(48.dp)
                                .border(1.dp, if (selected) NeonCyan else if (isTrend) ViralMagenta else StudioBorder, RoundedCornerShape(10.dp))
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { viewModel.selectCategory(cat) }
                                .padding(horizontal = 10.dp)
                                .testTag("category_${cat.name.lowercase()}")
                        ) {
                            Column(
                                verticalArrangement = Arrangement.Center,
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    "[${idx + 1}] ${cat.shortLabel}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) StudioVoid else TextPrimary
                                )
                                if (isTrend) {
                                    Text("3x", style = MaterialTheme.typography.labelSmall, color = if (selected) StudioVoid else TrophyGold)
                                }
                            }
                        }
                    }

                    // Big Record Hotkey Button
                    Button(
                        onClick = {
                            view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                            viewModel.onRecordTap()
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = StudioVoid),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                        modifier = Modifier
                            .height(54.dp)
                            .scale(recScale)
                            .testTag("record_button")
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Videocam, contentDescription = "Record", modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(5.dp))
                                Text("[R] RECORD", style = MaterialTheme.typography.labelLarge)
                            }
                            Text(
                                "+${GameConfig.formatCompact(GameConfig.viewsPerRecordTap(currentProfile, nowMs))} views",
                                style = MaterialTheme.typography.labelSmall,
                                color = StudioVoid.copy(alpha = 0.85f)
                            )
                        }
                    }

                    // Big Edit & Upload Hotkey Button
                    Button(
                        onClick = {
                            view.performHapticFeedback(HapticFeedbackConstants.CONFIRM)
                            viewModel.onEditAndUploadTap()
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (currentProfile.pendingViews > 0L) NeonEmerald else StudioCardElevated,
                            contentColor = if (currentProfile.pendingViews > 0L) StudioVoid else TextSecondary
                        ),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                        modifier = Modifier
                            .height(54.dp)
                            .testTag("edit_upload_button")
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Publish, contentDescription = "Edit and Upload", modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(5.dp))
                                Text("[E] UPLOAD", style = MaterialTheme.typography.labelLarge)
                            }
                            Text(
                                "${GameConfig.formatCompact(currentProfile.pendingViews)} pending",
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }

                    // Compact Auto toggles
                    AutoToggleMini(
                        label = if (currentProfile.autoRecordUnlocked) (if (currentProfile.autoRecordOn) "[Z] Rec ON" else "[Z] Rec OFF") else "[Z] $750",
                        active = currentProfile.autoRecordUnlocked && currentProfile.autoRecordOn,
                        accent = NeonCyan,
                        tag = "toggle_auto_record",
                        onClick = { viewModel.toggleAutoRecord() }
                    )
                    AutoToggleMini(
                        label = if (currentProfile.autoEditUnlocked) (if (currentProfile.autoEditOn) "[X] Edit ON" else "[X] Edit OFF") else "[X] Quest",
                        active = currentProfile.autoEditUnlocked && currentProfile.autoEditOn,
                        accent = NeonEmerald,
                        tag = "toggle_auto_edit",
                        onClick = { viewModel.toggleAutoEdit() }
                    )
                }

                Text(
                    text = "WASD: Walk Player  ·  SPACE: Jump  ·  SHIFT: Sprint  ·  Drag: Orbit  ·  Scroll: Zoom  ·  ESC: Close",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary.copy(alpha = 0.85f)
                )
            }
        }

        // --- RIGHT DESKTOP SLIDE-OUT SIDE DRAWER (Keeps 3D studio live on the left!) ---
        AnimatedVisibility(
            visible = activePanel != ActivePanel.NONE,
            enter = slideInHorizontally { it } + fadeIn(),
            exit = slideOutHorizontally { it } + fadeOut(),
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .fillMaxHeight()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(top = 56.dp, bottom = 8.dp, end = 8.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = StudioDeep,
                shadowElevation = 16.dp,
                modifier = Modifier
                    .width(356.dp)
                    .fillMaxHeight()
                    .border(1.5.dp, StudioBorder, RoundedCornerShape(20.dp))
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = when (activePanel) {
                                ActivePanel.UPGRADES -> "PC SHOP [U]"
                                ActivePanel.QUESTS -> "QUESTS [Q]"
                                ActivePanel.LEADERBOARD -> "RANKS [L]"
                                ActivePanel.PROFILE -> "STUDIO [P]"
                                ActivePanel.NONE -> ""
                            },
                            style = MaterialTheme.typography.labelLarge,
                            color = NeonCyan
                        )
                        IconButton(
                            onClick = { activePanel = ActivePanel.NONE },
                            modifier = Modifier.testTag("close_side_panel_button")
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = "Close panel", tint = TextPrimary)
                        }
                    }

                    Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        when (activePanel) {
                            ActivePanel.UPGRADES -> UpgradesSheetContent(
                                profile = currentProfile,
                                onUpgradeCamera = viewModel::upgradeCamera,
                                onUpgradeMic = viewModel::upgradeMic,
                                onUpgradePc = viewModel::upgradePc,
                                onUpgradeLighting = viewModel::upgradeLighting,
                                onBuyStudio = viewModel::buyStudioTier,
                                onHireEditor = viewModel::hireAiEditor,
                                onUnlockAutoRecord = viewModel::toggleAutoRecord,
                                onRebirth = viewModel::performRebirth,
                                modifier = Modifier.fillMaxSize()
                            )
                            ActivePanel.QUESTS -> QuestsSheetContent(
                                profile = currentProfile,
                                sponsorChallenge = sponsor,
                                onClaimStory = viewModel::claimStoryQuest,
                                onClaimDaily = viewModel::claimDailyQuest,
                                onStartSponsorChallenge = {
                                    viewModel.startSponsorChallenge()
                                    activePanel = ActivePanel.NONE
                                },
                                onTriggerGlobalTrend = viewModel::triggerGlobalTrendingEvent,
                                modifier = Modifier.fillMaxSize()
                            )
                            ActivePanel.LEADERBOARD -> LeaderboardSheetContent(
                                currentUserId = viewModel.currentUserId,
                                topSubsState = topSubs,
                                topCashState = topCash,
                                announcementsState = announcements,
                                onVisitStudio = { target ->
                                    activePanel = ActivePanel.NONE
                                    viewModel.visitCreatorStudio(target)
                                },
                                modifier = Modifier.fillMaxSize()
                            )
                            ActivePanel.PROFILE -> ProfileSheetContent(
                                profile = currentProfile,
                                onSaveCustomization = { name, colorIdx ->
                                    viewModel.updateProfileCustomization(name, colorIdx)
                                },
                                onSignOut = {
                                    viewModel.flushSaveBeforeSignOut()
                                    activePanel = ActivePanel.NONE
                                    signOutFromApp(credentialManager, scope)
                                }
                            )
                            ActivePanel.NONE -> Unit
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PcMetricChip(icon: ImageVector, value: String, accent: Color, label: String) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = StudioCard.copy(alpha = 0.92f),
        modifier = Modifier.border(1.dp, accent.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = label, tint = accent, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(5.dp))
            Text(value, style = MaterialTheme.typography.titleMedium, color = TextPrimary, maxLines = 1)
            Spacer(Modifier.width(4.dp))
            Text(label, style = MaterialTheme.typography.labelSmall, color = accent, maxLines = 1)
        }
    }
}

@Composable
private fun PcTabButton(
    icon: ImageVector,
    label: String,
    hotkey: String,
    accent: Color,
    active: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (active) accent.copy(alpha = 0.25f) else StudioCard.copy(alpha = 0.9f),
        modifier = Modifier
            .height(48.dp)
            .border(1.dp, if (active) accent else StudioBorder, RoundedCornerShape(10.dp))
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = label, tint = accent, modifier = Modifier.size(17.dp))
            Spacer(Modifier.width(4.dp))
            Text(label, style = MaterialTheme.typography.labelSmall, color = TextPrimary, maxLines = 1)
            Spacer(Modifier.width(4.dp))
            Surface(shape = RoundedCornerShape(4.dp), color = StudioVoid) {
                Text(hotkey, style = MaterialTheme.typography.labelSmall, color = accent, modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp))
            }
        }
    }
}

@Composable
private fun AutoToggleMini(label: String, active: Boolean, accent: Color, tag: String, onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (active) accent.copy(alpha = 0.25f) else StudioCard.copy(alpha = 0.9f),
        modifier = Modifier
            .height(48.dp)
            .border(1.dp, if (active) accent else StudioBorder, RoundedCornerShape(10.dp))
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .testTag(tag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Rounded.AutoMode, contentDescription = label, tint = if (active) accent else TextSecondary, modifier = Modifier.size(14.dp))
            Spacer(Modifier.width(4.dp))
            Text(label, style = MaterialTheme.typography.labelSmall, color = if (active) accent else TextSecondary, maxLines = 1)
        }
    }
}

@Composable
private fun WasdPadOverlay(
    wPressed: Boolean,
    aPressed: Boolean,
    sPressed: Boolean,
    dPressed: Boolean,
    onUp: (Boolean) -> Unit,
    onLeft: (Boolean) -> Unit,
    onDown: (Boolean) -> Unit,
    onRight: (Boolean) -> Unit,
    onJump: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        KeycapButton("W", wPressed, onPress = onUp, modifier = Modifier.testTag("key_w"))
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            KeycapButton("A", aPressed, onPress = onLeft, modifier = Modifier.testTag("key_a"))
            KeycapButton("S", sPressed, onPress = onDown, modifier = Modifier.testTag("key_s"))
            KeycapButton("D", dPressed, onPress = onRight, modifier = Modifier.testTag("key_d"))
        }
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = StudioCard.copy(alpha = 0.88f),
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .width(108.dp)
                .height(34.dp)
                .border(1.dp, TrophyGold.copy(alpha = 0.65f), RoundedCornerShape(8.dp))
                .clip(RoundedCornerShape(8.dp))
                .clickable(onClick = onJump)
                .testTag("key_jump")
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text("SPACE · JUMP", style = MaterialTheme.typography.labelSmall, color = TrophyGold)
            }
        }
    }
}

@Composable
private fun KeycapButton(
    label: String,
    pressed: Boolean,
    onPress: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = if (pressed) NeonCyan else StudioCard.copy(alpha = 0.86f),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .size(34.dp)
            .border(1.dp, if (pressed) NeonCyan else StudioBorder, RoundedCornerShape(8.dp))
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = {
                        onPress(true)
                        tryAwaitRelease()
                        onPress(false)
                    }
                )
            }
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (pressed) StudioVoid else TextPrimary
            )
        }
    }
}

@Composable
private fun VisitingControlsDeck(
    host: CreatorProfile,
    liked: Boolean,
    onBack: () -> Unit,
    onLike: () -> Unit,
    onCollab: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = StudioCard.copy(alpha = 0.94f),
        modifier = modifier
            .navigationBarsPadding()
            .padding(bottom = 12.dp)
            .border(1.5.dp, NeonCyan.copy(alpha = 0.6f), RoundedCornerShape(18.dp))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column {
                Text("Visiting ${host.creatorName}", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                Text("${host.studioEnum.displayName} · ♥ ${host.likesReceived}", style = MaterialTheme.typography.labelSmall, color = NeonCyan)
            }
            Button(
                onClick = onLike,
                enabled = !liked,
                colors = ButtonDefaults.buttonColors(containerColor = RedDiamond, contentColor = TextPrimary),
                modifier = Modifier.height(48.dp).testTag("like_studio_button")
            ) {
                Icon(if (liked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text(stringResource(if (liked) R.string.label_liked else R.string.label_like_studio))
            }
            Button(
                onClick = onCollab,
                colors = ButtonDefaults.buttonColors(containerColor = ViralMagenta, contentColor = TextPrimary),
                modifier = Modifier.height(48.dp).testTag("record_collab_button")
            ) {
                Icon(Icons.Rounded.GroupAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text(stringResource(R.string.label_record_collab))
            }
            Button(
                onClick = onBack,
                colors = ButtonDefaults.buttonColors(containerColor = StudioCardElevated, contentColor = TextPrimary),
                modifier = Modifier.height(48.dp).testTag("back_to_studio_button")
            ) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text("Exit")
            }
        }
    }
}

@Composable
private fun FloatingPopupBadge(
    popup: FloatingPopup,
    xPx: Int,
    yOffset: Int
) {
    val bgColor = when (popup.colorType) {
        PopupColor.VIEWS -> NeonCyan
        PopupColor.SUBS -> TrophyGold
        PopupColor.CASH -> NeonEmerald
        PopupColor.VIRAL -> ViralMagenta
    }
    AnimatedVisibility(
        visible = true,
        enter = slideInVertically { 36 } + fadeIn(),
        exit = slideOutVertically { -36 } + fadeOut()
    ) {
        Surface(
            shape = RoundedCornerShape(50.dp),
            color = bgColor,
            shadowElevation = 6.dp,
            modifier = Modifier.offset { IntOffset(xPx.coerceAtLeast(16), yOffset) }
        ) {
            Text(
                text = popup.text,
                style = MaterialTheme.typography.labelLarge,
                color = if (popup.colorType == PopupColor.VIRAL) TextPrimary else StudioVoid,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
            )
        }
    }
}
