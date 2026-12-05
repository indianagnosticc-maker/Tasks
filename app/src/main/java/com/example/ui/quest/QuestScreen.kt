package com.example.ui.quest

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.PlayerSlot
import com.example.data.UiState
import com.example.game.QuestWorldCanvas
import com.example.game.QuestWorldSimulation
import com.example.ui.theme.ErrorCoral
import com.example.ui.theme.LavenderBorder
import com.example.ui.theme.LavenderMuted
import com.example.ui.theme.PlayerOnePink
import com.example.ui.theme.QuestGold
import com.example.ui.theme.StarlightWhite
import com.example.ui.theme.TwilightDeep
import com.example.ui.theme.TwilightPanelBg
import kotlinx.coroutines.delay

private enum class ActiveDialog {
    NONE,
    COOP_FRIEND,
    QUEST_MENU,
    RESET_CONFIRM,
    VICTORY,
    REWARDS_INFO,
}

@Composable
fun QuestScreen(
    viewModel: QuestViewModel,
    onSignOut: () -> Unit,
) {
    val context = LocalContext.current
    val sessionState by viewModel.sessionState.collectAsStateWithLifecycle()
    val soloSlot by viewModel.soloControlSlot.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()

    when (val state = sessionState) {
        is UiState.Loading -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(TwilightDeep)
                    .windowInsetsPadding(WindowInsets.safeDrawing),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    CircularProgressIndicator(color = PlayerOnePink, strokeWidth = 3.dp)
                    Text(
                        text = stringResource(R.string.loading_world),
                        style = MaterialTheme.typography.titleMedium,
                        color = LavenderMuted,
                    )
                }
            }
        }

        is UiState.Error -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(TwilightDeep)
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(24.dp),
                contentAlignment = Alignment.Center,
            ) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = TwilightPanelBg,
                    border = BorderStroke(1.5.dp, ErrorCoral),
                ) {
                    Column(
                        modifier = Modifier.padding(22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            text = state.message,
                            style = MaterialTheme.typography.bodyLarge,
                            color = StarlightWhite,
                            textAlign = TextAlign.Center,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = { viewModel.initializeSession() },
                                colors = ButtonDefaults.buttonColors(containerColor = PlayerOnePink, contentColor = TwilightDeep),
                                modifier = Modifier.testTag("retry_session_button"),
                            ) {
                                Text(stringResource(R.string.retry))
                            }
                            Button(
                                onClick = onSignOut,
                                colors = ButtonDefaults.buttonColors(containerColor = TwilightDeep, contentColor = StarlightWhite),
                            ) {
                                Text(stringResource(R.string.menu_sign_out))
                            }
                        }
                    }
                }
            }
        }

        is UiState.Success -> {
            QuestPlayableStage(
                session = state.data,
                viewModel = viewModel,
                soloSlot = soloSlot,
                isBusy = isBusy,
                lockedWarning = context.getString(R.string.error_locked_bonus),
                copiedFormat = context.getString(R.string.coop_copied_msg),
                onSignOut = onSignOut,
            )
        }
    }
}

@Composable
private fun QuestPlayableStage(
    session: QuestSessionData,
    viewModel: QuestViewModel,
    soloSlot: PlayerSlot,
    isBusy: Boolean,
    lockedWarning: String,
    copiedFormat: String,
    onSignOut: () -> Unit,
) {
    val room = session.room
    val isHost = viewModel.isHost(room)
    val activeSlot = viewModel.activeSlotFor(room)
    val controlP1 = activeSlot == PlayerSlot.P1_HOST
    val collectedSet = remember(room.collectedCoins) { room.collectedCoins.toSet() }

    val simulation = remember(room.id) { QuestWorldSimulation() }
    var initializedCoordsForRoom by remember(room.id) { mutableStateOf(false) }

    // Hydrate starting positions once per room, and stream remote partner position in real time
    LaunchedEffect(room.id, room.hostPosX, room.hostPosY, room.guestPosX, room.guestPosY, room.hasJoinedFriend, controlP1) {
        if (!initializedCoordsForRoom) {
            simulation.p1.x = room.hostPosX.toFloat().coerceIn(0.05f, 0.94f)
            simulation.p1.y = room.hostPosY.toFloat().coerceIn(0.15f, 0.92f)
            simulation.p2.x = room.guestPosX.toFloat().coerceIn(0.05f, 0.94f)
            simulation.p2.y = room.guestPosY.toFloat().coerceIn(0.15f, 0.92f)
            initializedCoordsForRoom = true
        } else if (room.hasJoinedFriend) {
            if (controlP1) {
                simulation.remoteTargetX = room.guestPosX.toFloat()
                simulation.remoteTargetY = room.guestPosY.toFloat()
            } else {
                simulation.remoteTargetX = room.hostPosX.toFloat()
                simulation.remoteTargetY = room.hostPosY.toFloat()
            }
        }
    }

    var leftHeld by remember { mutableStateOf(false) }
    var rightHeld by remember { mutableStateOf(false) }
    var pendingJump by remember { mutableStateOf(false) }
    var frameTick by remember { mutableLongStateOf(0L) }
    var activeDialog by remember { mutableStateOf(ActiveDialog.NONE) }
    var showTooltip by remember { mutableStateOf(true) }
    var toastText by remember { mutableStateOf<String?>(null) }

    BackHandler(enabled = activeDialog != ActiveDialog.NONE) {
        activeDialog = ActiveDialog.NONE
    }

    // Collect one-shot UI/world effects from ViewModel
    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                is QuestEffect.ToastMessage -> toastText = effect.text
                is QuestEffect.TaskCelebrated -> simulation.triggerTaskCelebrate(effect.isP1, effect.rewardText)
                is QuestEffect.ShowVictoryDialog -> {
                    simulation.triggerVictoryFireworks()
                    activeDialog = ActiveDialog.VICTORY
                }
                is QuestEffect.ResetWorldPositions -> simulation.resetPositions()
            }
        }
    }

    // Auto-dismiss subtle floating toast banner
    LaunchedEffect(toastText) {
        if (toastText != null) {
            delay(2600)
            toastText = null
        }
    }

    // Always-fresh refs for 60fps loop
    val latestSession by rememberUpdatedState(session)
    val latestCollected by rememberUpdatedState(collectedSet)
    val latestControlP1 by rememberUpdatedState(controlP1)

    // Real-time 60fps platformer simulation loop
    LaunchedEffect(room.id) {
        var lastNs = withFrameNanos { it }
        while (true) {
            val now = withFrameNanos { it }
            val dt = ((now - lastNs) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
            lastNs = now

            val jumpNow = pendingJump
            if (jumpNow) pendingJump = false

            val currentRoom = latestSession.room
            simulation.step(
                dtRaw = dt,
                controlP1 = latestControlP1,
                moveLeft = leftHeld,
                moveRight = rightHeld,
                jumpPressedThisFrame = jumpNow,
                collectedCoins = latestCollected,
                isTwoPlayerOnline = currentRoom.hasJoinedFriend,
                onJump = { viewModel.soundEngine.playJump() },
                onLand = { viewModel.soundEngine.playSoftStep() },
                onCoinCollected = { coinId -> viewModel.onCoinCollected(currentRoom, coinId) },
                onCastlePortalReached = { viewModel.onCastlePortalReached(latestSession) },
                onSyncPosition = { nx, ny -> viewModel.onSyncPlayerPosition(currentRoom, nx, ny) },
            )
            frameTick++
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val availableWidth = maxWidth
        val isCompactHeight = maxHeight < 430.dp
        val isPortrait = availableWidth < maxHeight
        val leftColumnWidth = if (isPortrait) (availableWidth * 0.56f).coerceIn(190.dp, 260.dp) else (availableWidth * 0.255f).coerceIn(188.dp, 276.dp)
        val dpadWidth = if (isCompactHeight) 62.dp else 78.dp
        val dpadHeight = if (isCompactHeight) 48.dp else 58.dp
        val jumpSize = if (isCompactHeight) 60.dp else 76.dp
        val edgePad = if (isCompactHeight) 8.dp else 14.dp

        // Full-bleed twilight pixel-art platformer world
        QuestWorldCanvas(
            simulation = simulation,
            frameTick = frameTick,
            collectedCoins = collectedSet,
            completedTaskCount = session.combinedMainCompleted,
            goalCount = session.goalCount,
            activeControlIsP1 = controlP1,
            modifier = Modifier.fillMaxSize(),
        )

        // Safe-area HUD Overlay Layer (exact match to reference screenshot composition!)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = edgePad, vertical = if (isCompactHeight) 6.dp else 10.dp),
        ) {
            // 1. Top-Left & Left Column: Daily Quest card + Tasks (5/6) panel
            Column(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .width(leftColumnWidth)
                    .fillMaxHeight(if (isPortrait) 0.54f else 0.78f),
                verticalArrangement = Arrangement.spacedBy(if (isCompactHeight) 6.dp else 9.dp),
            ) {
                DailyQuestHeaderCard(
                    completedCount = session.combinedMainCompleted,
                    goalCount = session.goalCount,
                    rewardClaimed = room.rewardClaimed,
                    rewardStars = room.rewardStars.toInt(),
                    compact = isCompactHeight,
                    onClick = { activeDialog = ActiveDialog.QUEST_MENU },
                    modifier = Modifier.fillMaxWidth(),
                )

                TasksPanelCard(
                    tasks = session.tasks,
                    unlockedCount = session.unlockedTaskCount,
                    bonusUnlocked = session.bonusUnlocked,
                    activeSlot = activeSlot,
                    isHost = isHost,
                    compact = isCompactHeight,
                    onToggleTask = { task ->
                        viewModel.onToggleTask(session, task, lockedWarning)
                    },
                    onRefreshClick = { activeDialog = ActiveDialog.RESET_CONFIRM },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = if (isCompactHeight) 186.dp else 280.dp),
                )
            }

            // 2. Top-Center Floating Journey Banner (shown cleanly on wide/landscape screens)
            if (!isPortrait && availableWidth >= 600.dp) {
                JourneyBannerPill(
                    completedCount = session.combinedMainCompleted,
                    goalCount = session.goalCount,
                    rewardClaimed = room.rewardClaimed,
                    compact = isCompactHeight,
                    modifier = Modifier.align(Alignment.TopCenter),
                )
            }

            // 3. Top-Right Player Cards ("You" & "Friend") + Sound Toggle Button beneath Friend card
            Column(
                modifier = Modifier.align(Alignment.TopEnd),
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(if (isCompactHeight) 3.dp else 6.dp),
            ) {
                if (isPortrait) {
                    PlayerStatusCard(
                        name = if (isHost) stringResource(R.string.player_you) else room.hostName,
                        completedCount = session.hostMainCompleted,
                        goalCount = session.goalCount,
                        isPlayerOne = true,
                        isActiveControlled = controlP1,
                        isOnlinePartner = room.hasJoinedFriend,
                        compact = true,
                        onClick = { activeDialog = ActiveDialog.QUEST_MENU },
                    )
                    PlayerStatusCard(
                        name = if (!isHost) stringResource(R.string.player_you) else room.guestName,
                        completedCount = session.guestMainCompleted,
                        goalCount = session.goalCount,
                        isPlayerOne = false,
                        isActiveControlled = !controlP1,
                        isOnlinePartner = room.hasJoinedFriend,
                        compact = true,
                        onClick = { activeDialog = ActiveDialog.COOP_FRIEND },
                    )
                } else {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(if (isCompactHeight) 6.dp else 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        PlayerStatusCard(
                            name = if (isHost) stringResource(R.string.player_you) else room.hostName,
                            completedCount = session.hostMainCompleted,
                            goalCount = session.goalCount,
                            isPlayerOne = true,
                            isActiveControlled = controlP1,
                            isOnlinePartner = room.hasJoinedFriend,
                            compact = isCompactHeight,
                            onClick = { activeDialog = ActiveDialog.QUEST_MENU },
                        )
                        PlayerStatusCard(
                            name = if (!isHost) stringResource(R.string.player_you) else room.guestName,
                            completedCount = session.guestMainCompleted,
                            goalCount = session.goalCount,
                            isPlayerOne = false,
                            isActiveControlled = !controlP1,
                            isOnlinePartner = room.hasJoinedFriend,
                            compact = isCompactHeight,
                            onClick = { activeDialog = ActiveDialog.COOP_FRIEND },
                        )
                    }
                }

                SoundToggleButton(
                    soundEnabled = session.profile.soundEnabled,
                    onClick = { viewModel.onToggleSound(session.profile.soundEnabled) },
                )
            }

            // 4. Bottom-Left Direction Pad (◀ and ▶)
            DirectionPadControls(
                buttonWidth = dpadWidth,
                buttonHeight = dpadHeight,
                onLeftHeldChange = { leftHeld = it },
                onRightHeldChange = { rightHeld = it },
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(bottom = 2.dp),
            )

            // 5. Bottom-Center Rewards Pill ("Rewards: ★ +50 (Both)")
            RewardsPill(
                rewardStars = room.rewardStars.toInt(),
                rewardReady = session.rewardReadyToClaim,
                rewardClaimed = room.rewardClaimed,
                onClick = {
                    if (session.bonusUnlocked) {
                        simulation.triggerVictoryFireworks()
                        activeDialog = ActiveDialog.VICTORY
                    } else {
                        activeDialog = ActiveDialog.REWARDS_INFO
                    }
                },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 2.dp),
            )

            // 6. Bottom-Right Tooltip Bubble ("Reach the top together!") + Jump Button (^)
            JumpControlWithTooltip(
                buttonSize = jumpSize,
                bonusUnlocked = session.bonusUnlocked,
                showTooltip = showTooltip,
                onDismissTooltip = { showTooltip = false },
                onJumpPressed = { pendingJump = true },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(bottom = 2.dp),
            )

            // 7. Subtle ephemeral feedback toast floating cleanly below center banner
            AnimatedVisibility(
                visible = toastText != null,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = if (isCompactHeight) 50.dp else 66.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = TwilightDeep.copy(alpha = 0.92f),
                    border = BorderStroke(1.2.dp, QuestGold.copy(alpha = 0.85f)),
                ) {
                    Text(
                        text = toastText.orEmpty(),
                        style = MaterialTheme.typography.labelMedium,
                        color = StarlightWhite,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                    )
                }
            }
        }

        // Cozy Twilight Modal Dialogs
        when (activeDialog) {
            ActiveDialog.NONE -> Unit

            ActiveDialog.COOP_FRIEND -> {
                CoopFriendDialog(
                    session = session,
                    soloSlot = soloSlot,
                    isHost = isHost,
                    isBusy = isBusy,
                    onDismiss = { activeDialog = ActiveDialog.NONE },
                    onCodeCopied = { code ->
                        toastText = String.format(copiedFormat, code)
                    },
                    onJoinRoom = { code ->
                        viewModel.onJoinRoom(code, session.profile.displayName) {
                            activeDialog = ActiveDialog.NONE
                        }
                    },
                    onStartOwnRoom = {
                        viewModel.onStartOwnRoom(session.profile.displayName) {
                            activeDialog = ActiveDialog.NONE
                        }
                    },
                    onSelectSoloSlot = { slot ->
                        viewModel.setSoloControlSlot(slot)
                        toastText = if (slot == PlayerSlot.P1_HOST) "Now controlling P1 (You)" else "Now controlling P2 (Friend)"
                    },
                )
            }

            ActiveDialog.QUEST_MENU -> {
                QuestMenuDialog(
                    session = session,
                    isHost = isHost,
                    isBusy = isBusy,
                    onDismiss = { activeDialog = ActiveDialog.NONE },
                    onAddCustomTask = { title, reward ->
                        viewModel.onAddCustomTask(session, title, reward) {}
                    },
                    onDeleteCustomTask = { task ->
                        viewModel.onDeleteCustomTask(room, task.id)
                    },
                    onSignOut = {
                        activeDialog = ActiveDialog.NONE
                        onSignOut()
                    },
                )
            }

            ActiveDialog.RESET_CONFIRM -> {
                ResetQuestDialog(
                    isBusy = isBusy,
                    onDismiss = { activeDialog = ActiveDialog.NONE },
                    onConfirmReset = {
                        viewModel.onResetQuest(session)
                        activeDialog = ActiveDialog.NONE
                    },
                )
            }

            ActiveDialog.VICTORY -> {
                VictoryRewardDialog(
                    partnerName = if (isHost) room.guestName else room.hostName,
                    rewardStars = room.rewardStars.toInt(),
                    alreadyClaimed = room.rewardClaimed,
                    isHost = isHost,
                    isBusy = isBusy,
                    onDismiss = { activeDialog = ActiveDialog.NONE },
                    onClaim = {
                        viewModel.onClaimReward(room)
                        simulation.triggerVictoryFireworks()
                    },
                    onStartNewDay = {
                        viewModel.onResetQuest(session)
                        activeDialog = ActiveDialog.NONE
                    },
                )
            }

            ActiveDialog.REWARDS_INFO -> {
                RewardsInfoDialog(
                    completedCount = session.combinedMainCompleted,
                    goalCount = session.goalCount,
                    rewardStars = room.rewardStars.toInt(),
                    onDismiss = { activeDialog = ActiveDialog.NONE },
                )
            }
        }
    }
}
