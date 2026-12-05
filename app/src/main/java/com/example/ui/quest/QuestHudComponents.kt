package com.example.ui.quest

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.PlayerSlot
import com.example.data.QuestTask
import com.example.game.PixelSprites
import com.example.ui.theme.ControlArrowTint
import com.example.ui.theme.LavenderBorder
import com.example.ui.theme.LavenderBorderSoft
import com.example.ui.theme.LavenderDim
import com.example.ui.theme.LavenderDivider
import com.example.ui.theme.LavenderMuted
import com.example.ui.theme.MintComplete
import com.example.ui.theme.PlayerOneBarTrack
import com.example.ui.theme.PlayerOneBorder
import com.example.ui.theme.PlayerOnePink
import com.example.ui.theme.PlayerOnePinkLight
import com.example.ui.theme.PlayerTwoBarTrack
import com.example.ui.theme.PlayerTwoBlue
import com.example.ui.theme.PlayerTwoBlueLight
import com.example.ui.theme.PlayerTwoBorder
import com.example.ui.theme.QuestGold
import com.example.ui.theme.QuestGoldBright
import com.example.ui.theme.StarlightWhite
import com.example.ui.theme.TwilightControlBg
import com.example.ui.theme.TwilightControlPressed
import com.example.ui.theme.TwilightPanelBg
import com.example.ui.theme.TwilightPanelDark

private fun panelBorderBrush(): Brush = Brush.verticalGradient(
    colors = listOf(LavenderBorder, LavenderBorderSoft)
)

/**
 * Top-left Daily Quest header card matching the reference screenshot:
 * pixel calendar icon, "Daily Quest", subtitle, and pill progress bar ("0 / 5").
 */
@Composable
fun DailyQuestHeaderCard(
    completedCount: Int,
    goalCount: Int,
    rewardClaimed: Boolean,
    rewardStars: Int,
    compact: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val progress by animateFloatAsState(
        targetValue = (completedCount.toFloat() / goalCount.coerceAtLeast(1)).coerceIn(0f, 1f),
        animationSpec = spring(dampingRatio = 0.75f, stiffness = 260f),
        label = "quest_progress",
    )
    val subtitle = when {
        rewardClaimed -> stringResource(R.string.daily_quest_subtitle_claimed, rewardStars)
        completedCount >= goalCount -> stringResource(R.string.daily_quest_subtitle_ready)
        else -> stringResource(R.string.daily_quest_subtitle, goalCount)
    }

    val shape = RoundedCornerShape(if (compact) 14.dp else 16.dp)
    Box(
        modifier = modifier
            .clip(shape)
            .background(TwilightPanelBg)
            .border(1.3.dp, panelBorderBrush(), shape)
            .clickable(onClick = onClick)
            .testTag("daily_quest_header_card")
            .padding(horizontal = if (compact) 10.dp else 13.dp, vertical = if (compact) 7.dp else 9.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(if (compact) 5.dp else 7.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 10.dp),
            ) {
                Image(
                    bitmap = PixelSprites.pixelCalendar,
                    contentDescription = stringResource(R.string.cd_open_menu),
                    filterQuality = FilterQuality.None,
                    modifier = Modifier.size(if (compact) 26.dp else 32.dp),
                )
                Column {
                    Text(
                        text = stringResource(R.string.daily_quest_title),
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontSize = if (compact) 15.sp else 18.sp,
                            lineHeight = if (compact) 17.sp else 20.sp,
                        ),
                        color = StarlightWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = if (compact) 10.sp else 11.5.sp,
                        ),
                        color = LavenderMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            // Recessed pill progress bar ("0 / 5")
            val barShape = RoundedCornerShape(50)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (compact) 15.dp else 17.dp)
                    .clip(barShape)
                    .background(TwilightPanelDark)
                    .border(1.dp, LavenderBorderSoft, barShape),
                contentAlignment = Alignment.Center,
            ) {
                if (progress > 0f) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .fillMaxHeight()
                            .fillMaxWidth(progress)
                            .clip(barShape)
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(PlayerOnePink, Color(0xFFB594FF), QuestGold)
                                )
                            )
                    )
                }
                Text(
                    text = stringResource(R.string.progress_fraction, completedCount.coerceAtMost(goalCount), goalCount),
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontSize = if (compact) 10.sp else 11.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = StarlightWhite,
                )
            }
        }
    }
}

/**
 * Left vertical "Tasks (5/6)" panel matching the exact layout & colors of the reference screenshot.
 */
@Composable
fun TasksPanelCard(
    tasks: List<QuestTask>,
    unlockedCount: Int,
    bonusUnlocked: Boolean,
    activeSlot: PlayerSlot,
    isHost: Boolean,
    compact: Boolean,
    onToggleTask: (QuestTask) -> Unit,
    onRefreshClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(if (compact) 13.dp else 15.dp)
    Box(
        modifier = modifier
            .clip(shape)
            .background(TwilightPanelBg)
            .border(1.3.dp, panelBorderBrush(), shape)
            .testTag("tasks_panel_card")
    ) {
        Column {
            // Header row: Star + "Tasks (5/6)" + Refresh button
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        start = if (compact) 9.dp else 11.dp,
                        end = if (compact) 4.dp else 6.dp,
                        top = if (compact) 5.dp else 7.dp,
                        bottom = if (compact) 4.dp else 6.dp,
                    ),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Image(
                    bitmap = PixelSprites.pixelStar,
                    contentDescription = null,
                    filterQuality = FilterQuality.None,
                    modifier = Modifier.size(if (compact) 16.dp else 19.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = buildAnnotatedString {
                        withStyle(SpanStyle(color = StarlightWhite, fontWeight = FontWeight.SemiBold)) {
                            append(stringResource(R.string.tasks_header_format))
                            append("  ")
                        }
                        withStyle(SpanStyle(color = QuestGold, fontWeight = FontWeight.SemiBold)) {
                            append(stringResource(R.string.tasks_count_format, unlockedCount, tasks.size))
                        }
                    },
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = if (compact) 13.sp else 15.sp,
                    ),
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                )
                if (isHost) {
                    Box(
                        modifier = Modifier
                            .size(if (compact) 28.dp else 32.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onRefreshClick)
                            .testTag("refresh_tasks_button"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Sync,
                            contentDescription = stringResource(R.string.cd_refresh_tasks),
                            tint = LavenderMuted,
                            modifier = Modifier.size(if (compact) 15.dp else 17.dp),
                        )
                    }
                }
            }

            HorizontalDivider(thickness = 1.dp, color = LavenderBorderSoft.copy(alpha = 0.55f))

            LazyColumn(
                modifier = Modifier.fillMaxWidth(),
            ) {
                itemsIndexed(tasks, key = { _, t -> t.id }) { index, task ->
                    val isLocked = task.bonusLocked && !bonusUnlocked
                    val checkedByActive = if (activeSlot == PlayerSlot.P1_HOST) task.completedByHost else task.completedByGuest
                    val checkedByPartner = if (activeSlot == PlayerSlot.P1_HOST) task.completedByGuest else task.completedByHost

                    TaskRowItem(
                        task = task,
                        isLocked = isLocked,
                        checkedByActive = checkedByActive,
                        checkedByPartner = checkedByPartner,
                        activeIsP1 = activeSlot == PlayerSlot.P1_HOST,
                        compact = compact,
                        onClick = { onToggleTask(task) },
                    )

                    if (index < tasks.lastIndex) {
                        HorizontalDivider(
                            thickness = 0.75.dp,
                            color = LavenderDivider,
                            modifier = Modifier.padding(horizontal = 8.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TaskRowItem(
    task: QuestTask,
    isLocked: Boolean,
    checkedByActive: Boolean,
    checkedByPartner: Boolean,
    activeIsP1: Boolean,
    compact: Boolean,
    onClick: () -> Unit,
) {
    val activeAccent = if (activeIsP1) PlayerOnePink else PlayerTwoBlue
    val partnerAccent = if (activeIsP1) PlayerTwoBlue else PlayerOnePink
    val checkBg by animateColorAsState(
        targetValue = if (checkedByActive) activeAccent else Color.Transparent,
        animationSpec = tween(180),
        label = "check_bg",
    )
    val rowBg by animateColorAsState(
        targetValue = when {
            task.bonusLocked && !isLocked && !checkedByActive -> QuestGold.copy(alpha = 0.08f)
            checkedByActive -> activeAccent.copy(alpha = 0.10f)
            else -> Color.Transparent
        },
        animationSpec = tween(220),
        label = "row_bg",
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(rowBg)
            .clickable(onClick = onClick)
            .testTag("task_row_${task.id}")
            .padding(
                horizontal = if (compact) 8.dp else 10.dp,
                vertical = if (compact) 4.5.dp else 6.5.dp,
            ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (isLocked) {
            Icon(
                imageVector = Icons.Rounded.Lock,
                contentDescription = stringResource(R.string.cd_task_locked),
                tint = LavenderDim,
                modifier = Modifier.size(if (compact) 14.dp else 16.dp),
            )
        } else {
            Box(
                modifier = Modifier
                    .size(if (compact) 14.dp else 16.dp)
                    .clip(CircleShape)
                    .background(checkBg)
                    .border(
                        width = 1.4.dp,
                        color = when {
                            checkedByActive -> activeAccent
                            task.bonusLocked -> QuestGold
                            else -> LavenderBorder
                        },
                        shape = CircleShape,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                if (checkedByActive) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = stringResource(R.string.cd_task_complete),
                        tint = Color(0xFF1E173B),
                        modifier = Modifier.size(if (compact) 10.dp else 12.dp),
                    )
                }
            }
        }

        Spacer(modifier = Modifier.width(if (compact) 7.dp else 9.dp))

        Text(
            text = task.title,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontSize = if (compact) 10.5.sp else 12.sp,
                textDecoration = if (checkedByActive) TextDecoration.LineThrough else TextDecoration.None,
            ),
            color = when {
                isLocked -> LavenderDim
                checkedByActive -> LavenderMuted.copy(alpha = 0.78f)
                task.bonusLocked -> QuestGoldBright
                else -> StarlightWhite
            },
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )

        if (checkedByPartner && !isLocked) {
            Box(
                modifier = Modifier
                    .padding(end = 4.dp)
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(partnerAccent)
            )
        }

        Image(
            bitmap = if (isLocked) PixelSprites.pixelStarMuted else PixelSprites.pixelStar,
            contentDescription = null,
            filterQuality = FilterQuality.None,
            modifier = Modifier.size(if (compact) 11.dp else 13.dp),
        )
        Spacer(modifier = Modifier.width(2.5.dp))
        Text(
            text = stringResource(R.string.star_reward_format, task.starReward.toInt()),
            style = MaterialTheme.typography.labelMedium.copy(
                fontSize = if (compact) 9.8.sp else 11.sp,
            ),
            color = if (isLocked) LavenderDim else if (checkedByActive) MintComplete else StarlightWhite,
        )
    }
}

/**
 * Top-center floating journey status banner: glowing star + title + subtitle.
 */
@Composable
fun JourneyBannerPill(
    completedCount: Int,
    goalCount: Int,
    rewardClaimed: Boolean,
    compact: Boolean,
    modifier: Modifier = Modifier,
) {
    val (title, subtitle) = when {
        rewardClaimed -> stringResource(R.string.journey_banner_complete_title) to stringResource(R.string.journey_banner_complete_subtitle)
        completedCount >= goalCount -> stringResource(R.string.journey_banner_unlocked_title) to stringResource(R.string.journey_banner_unlocked_subtitle)
        completedCount >= (goalCount + 1) / 2 -> stringResource(R.string.journey_banner_halfway_title) to stringResource(R.string.journey_banner_halfway_subtitle)
        else -> stringResource(R.string.journey_banner_title) to stringResource(R.string.journey_banner_subtitle)
    }

    val infinite = rememberInfiniteTransition(label = "banner_star")
    val starScale by infinite.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(tween(1200), RepeatMode.Reverse),
        label = "banner_star_scale",
    )

    val shape = RoundedCornerShape(16.dp)
    Row(
        modifier = modifier
            .clip(shape)
            .background(TwilightPanelBg)
            .border(1.2.dp, if (completedCount >= goalCount) Brush.horizontalGradient(listOf(QuestGold, PlayerOnePink, QuestGold)) else panelBorderBrush(), shape)
            .testTag("journey_banner_pill")
            .padding(horizontal = if (compact) 11.dp else 16.dp, vertical = if (compact) 6.dp else 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 10.dp),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Image(
                bitmap = PixelSprites.pixelStar,
                contentDescription = null,
                filterQuality = FilterQuality.None,
                modifier = Modifier
                    .size(if (compact) 21.dp else 26.dp)
                    .scale(starScale),
            )
        }
        Column {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontSize = if (compact) 12.5.sp else 14.5.sp,
                ),
                color = StarlightWhite,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontSize = if (compact) 9.5.sp else 10.8.sp,
                ),
                color = LavenderMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/**
 * Top-right player status card ("You" pink-bordered or "Friend" blue-bordered)
 * using the generated 16-bit chibi anime avatar portraits.
 */
@Composable
fun PlayerStatusCard(
    name: String,
    completedCount: Int,
    goalCount: Int,
    isPlayerOne: Boolean,
    isActiveControlled: Boolean,
    isOnlinePartner: Boolean,
    compact: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val borderColor = if (isPlayerOne) PlayerOneBorder else PlayerTwoBorder
    val fillColors = if (isPlayerOne) {
        listOf(PlayerOnePink, PlayerOnePinkLight)
    } else {
        listOf(PlayerTwoBlue, PlayerTwoBlueLight)
    }
    val trackColor = if (isPlayerOne) PlayerOneBarTrack else PlayerTwoBarTrack
    val avatarRes = if (isPlayerOne) {
        R.drawable.img_avatar_you_1796454731424
    } else {
        R.drawable.img_avatar_friend_1796454732840
    }
    val progress by animateFloatAsState(
        targetValue = (completedCount.toFloat() / goalCount.coerceAtLeast(1)).coerceIn(0f, 1f),
        animationSpec = spring(dampingRatio = 0.75f, stiffness = 260f),
        label = "player_progress",
    )

    val shape = RoundedCornerShape(if (compact) 13.dp else 15.dp)
    Row(
        modifier = modifier
            .widthIn(min = if (compact) 104.dp else 128.dp, max = if (compact) 130.dp else 156.dp)
            .clip(shape)
            .background(TwilightPanelBg)
            .border(if (isActiveControlled) 1.9.dp else 1.2.dp, borderColor, shape)
            .clickable(onClick = onClick)
            .testTag(if (isPlayerOne) "player_you_card" else "player_friend_card")
            .padding(horizontal = if (compact) 6.dp else 8.dp, vertical = if (compact) 5.dp else 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 8.dp),
    ) {
        Box {
            Image(
                painter = painterResource(id = avatarRes),
                contentDescription = stringResource(if (isPlayerOne) R.string.cd_avatar_you else R.string.cd_avatar_friend),
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(if (compact) 34.dp else 42.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(Color(0xFF231E46)),
            )
            if (!isPlayerOne && isOnlinePartner) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .size(9.dp)
                        .clip(CircleShape)
                        .background(MintComplete)
                        .border(1.5.dp, Color(0xFF1F1A40), CircleShape)
                )
            }
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.5.dp),
        ) {
            Text(
                text = name,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontSize = if (compact) 11.5.sp else 13.sp,
                ),
                color = StarlightWhite,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Image(
                    bitmap = PixelSprites.pixelStar,
                    contentDescription = null,
                    filterQuality = FilterQuality.None,
                    modifier = Modifier.size(if (compact) 10.dp else 12.dp),
                )
                Text(
                    text = stringResource(R.string.progress_fraction, completedCount.coerceAtMost(goalCount), goalCount),
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontSize = if (compact) 10.sp else 11.5.sp,
                    ),
                    color = StarlightWhite,
                )
            }
            // Horizontal pastel pink / sky-blue progress bar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (compact) 6.dp else 7.dp)
                    .clip(RoundedCornerShape(50))
                    .background(trackColor),
            ) {
                val fillFrac = if (progress > 0f) progress else 0.14f
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(fillFrac)
                        .clip(RoundedCornerShape(50))
                        .background(
                            Brush.horizontalGradient(
                                colors = if (progress > 0f) fillColors else fillColors.map { it.copy(alpha = 0.55f) }
                            )
                        )
                )
            }
        }
    }
}

/**
 * Sound mute/unmute button placed directly beneath the Friend card on the right edge.
 */
@Composable
fun SoundToggleButton(
    soundEnabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(12.dp)
    Box(
        modifier = modifier
            .size(48.dp) // 48dp accessible touch target
            .clickable(onClick = onClick, role = Role.Button)
            .testTag("sound_toggle_button"),
        contentAlignment = Alignment.CenterEnd,
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(shape)
                .background(TwilightPanelBg)
                .border(1.2.dp, LavenderBorderSoft, shape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = if (soundEnabled) Icons.AutoMirrored.Rounded.VolumeUp else Icons.AutoMirrored.Rounded.VolumeOff,
                contentDescription = stringResource(if (soundEnabled) R.string.cd_sound_on else R.string.cd_sound_off),
                tint = if (soundEnabled) StarlightWhite else LavenderDim,
                modifier = Modifier.size(19.dp),
            )
        }
    }
}

/**
 * Bottom-left multi-touch hold D-pad buttons (Left ◀ and Right ▶) matching the exact
 * rounded translucent indigo bevel boxes in the screenshot.
 */
@Composable
fun DirectionPadControls(
    buttonWidth: Dp,
    buttonHeight: Dp,
    onLeftHeldChange: (Boolean) -> Unit,
    onRightHeldChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        HoldControlButton(
            width = buttonWidth,
            height = buttonHeight,
            contentDesc = stringResource(R.string.cd_move_left),
            tag = "dpad_left_button",
            onHeldChange = onLeftHeldChange,
        ) {
            Canvas(modifier = Modifier.size(buttonHeight * 0.42f)) {
                val p = Path().apply {
                    moveTo(size.width * 0.72f, size.height * 0.14f)
                    lineTo(size.width * 0.22f, size.height * 0.50f)
                    lineTo(size.width * 0.72f, size.height * 0.86f)
                    close()
                }
                drawPath(p, color = ControlArrowTint)
            }
        }

        HoldControlButton(
            width = buttonWidth,
            height = buttonHeight,
            contentDesc = stringResource(R.string.cd_move_right),
            tag = "dpad_right_button",
            onHeldChange = onRightHeldChange,
        ) {
            Canvas(modifier = Modifier.size(buttonHeight * 0.42f)) {
                val p = Path().apply {
                    moveTo(size.width * 0.28f, size.height * 0.14f)
                    lineTo(size.width * 0.78f, size.height * 0.50f)
                    lineTo(size.width * 0.28f, size.height * 0.86f)
                    close()
                }
                drawPath(p, color = ControlArrowTint)
            }
        }
    }
}

@Composable
private fun HoldControlButton(
    width: Dp,
    height: Dp,
    contentDesc: String,
    tag: String,
    onHeldChange: (Boolean) -> Unit,
    content: @Composable () -> Unit,
) {
    var pressed by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.92f else 1f,
        animationSpec = spring(stiffness = 600f),
        label = "ctrl_scale",
    )
    val shape = RoundedCornerShape(15.dp)

    Box(
        modifier = Modifier
            .size(width = width.coerceAtLeast(48.dp), height = height.coerceAtLeast(48.dp))
            .scale(scale)
            .clip(shape)
            .background(if (pressed) TwilightControlPressed else TwilightControlBg)
            .border(
                width = 1.6.dp,
                brush = Brush.verticalGradient(
                    colors = if (pressed) listOf(StarlightWhite, LavenderBorder) else listOf(LavenderBorder, LavenderBorderSoft)
                ),
                shape = shape,
            )
            .semantics {
                contentDescription = contentDesc
                role = Role.Button
            }
            .testTag(tag)
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    pressed = true
                    onHeldChange(true)
                    try {
                        waitForUpOrCancellation()
                    } finally {
                        pressed = false
                        onHeldChange(false)
                    }
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}

/**
 * Bottom-right floating heart tooltip speech bubble ("Reach the top together!")
 * hovering right over the large translucent Jump button (^).
 */
@Composable
fun JumpControlWithTooltip(
    buttonSize: Dp,
    bonusUnlocked: Boolean,
    showTooltip: Boolean,
    onDismissTooltip: () -> Unit,
    onJumpPressed: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val infinite = rememberInfiniteTransition(label = "tooltip_bob")
    val bobDp by infinite.animateFloat(
        initialValue = 0f,
        targetValue = -4f,
        animationSpec = infiniteRepeatable(tween(1500), RepeatMode.Reverse),
        label = "tooltip_bob_y",
    )

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.End,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (showTooltip) {
            Column(
                horizontalAlignment = Alignment.End,
                modifier = Modifier
                    .offset(y = bobDp.dp)
                    .clickable(onClick = onDismissTooltip)
                    .testTag("reach_top_tooltip"),
            ) {
                val bubbleShape = RoundedCornerShape(12.dp)
                Row(
                    modifier = Modifier
                        .clip(bubbleShape)
                        .background(TwilightPanelBg)
                        .border(
                            1.2.dp,
                            if (bonusUnlocked) QuestGold else LavenderBorderSoft,
                            bubbleShape,
                        )
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                ) {
                    Image(
                        bitmap = PixelSprites.pixelHeart,
                        contentDescription = null,
                        filterQuality = FilterQuality.None,
                        modifier = Modifier.size(15.dp),
                    )
                    Text(
                        text = stringResource(if (bonusUnlocked) R.string.tooltip_castle_open else R.string.tooltip_reach_top),
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = 10.8.sp,
                            lineHeight = 13.5.sp,
                        ),
                        color = StarlightWhite,
                    )
                }
                // Downward speech-bubble pointer triangle pointing to Jump button
                Canvas(
                    modifier = Modifier
                        .padding(end = buttonSize * 0.42f)
                        .size(width = 12.dp, height = 6.dp)
                ) {
                    val tri = Path().apply {
                        moveTo(0f, 0f)
                        lineTo(size.width, 0f)
                        lineTo(size.width * 0.5f, size.height)
                        close()
                    }
                    drawPath(tri, TwilightPanelBg)
                }
            }
        }

        var pressed by remember { mutableStateOf(false) }
        val scale by animateFloatAsState(
            targetValue = if (pressed) 0.90f else 1f,
            animationSpec = spring(stiffness = 650f),
            label = "jump_scale",
        )
        val shape = RoundedCornerShape(18.dp)
        val jumpDesc = stringResource(R.string.cd_jump)

        Box(
            modifier = Modifier
                .size(buttonSize.coerceAtLeast(56.dp))
                .scale(scale)
                .clip(shape)
                .background(if (pressed) TwilightControlPressed else TwilightControlBg)
                .border(
                    width = 1.8.dp,
                    brush = Brush.verticalGradient(
                        colors = if (pressed) listOf(StarlightWhite, LavenderBorder) else listOf(LavenderBorder, LavenderBorderSoft)
                    ),
                    shape = shape,
                )
                .semantics {
                    contentDescription = jumpDesc
                    role = Role.Button
                }
                .testTag("jump_button")
                .pointerInput(Unit) {
                    awaitEachGesture {
                        awaitFirstDown(requireUnconsumed = false)
                        pressed = true
                        onJumpPressed()
                        try {
                            waitForUpOrCancellation()
                        } finally {
                            pressed = false
                        }
                    }
                },
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.size(buttonSize * 0.42f)) {
                val chevron = Path().apply {
                    moveTo(size.width * 0.14f, size.height * 0.68f)
                    lineTo(size.width * 0.50f, size.height * 0.28f)
                    lineTo(size.width * 0.86f, size.height * 0.68f)
                }
                drawPath(
                    path = chevron,
                    color = ControlArrowTint,
                    style = Stroke(
                        width = size.minDimension * 0.24f,
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round,
                    ),
                )
            }
        }
    }
}

/**
 * Bottom-center Rewards pill: pixel Gift box + "Rewards: ★ +50 (Both)".
 * Pulses golden when ready to claim!
 */
@Composable
fun RewardsPill(
    rewardStars: Int,
    rewardReady: Boolean,
    rewardClaimed: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val infinite = rememberInfiniteTransition(label = "reward_pulse")
    val pulseScale by infinite.animateFloat(
        initialValue = 1f,
        targetValue = if (rewardReady) 1.05f else 1f,
        animationSpec = infiniteRepeatable(tween(750), RepeatMode.Reverse),
        label = "reward_scale",
    )
    val shape = RoundedCornerShape(13.dp)

    Surface(
        onClick = onClick,
        modifier = modifier
            .scale(pulseScale)
            .testTag("rewards_pill_button"),
        shape = shape,
        color = TwilightPanelBg,
        border = BorderStroke(
            width = if (rewardReady) 1.8.dp else 1.2.dp,
            color = when {
                rewardReady -> QuestGold
                rewardClaimed -> MintComplete
                else -> LavenderBorderSoft
            },
        ),
        shadowElevation = if (rewardReady) 8.dp else 4.dp,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Image(
                bitmap = PixelSprites.pixelGift,
                contentDescription = null,
                filterQuality = FilterQuality.None,
                modifier = Modifier.size(24.dp),
            )
            when {
                rewardClaimed -> {
                    Text(
                        text = stringResource(R.string.rewards_claimed_badge, rewardStars),
                        style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp),
                        color = MintComplete,
                    )
                }
                rewardReady -> {
                    Image(
                        bitmap = PixelSprites.pixelStar,
                        contentDescription = null,
                        filterQuality = FilterQuality.None,
                        modifier = Modifier.size(14.dp),
                    )
                    Text(
                        text = stringResource(R.string.rewards_claim_now, rewardStars),
                        style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp),
                        color = QuestGoldBright,
                    )
                }
                else -> {
                    Text(
                        text = stringResource(R.string.rewards_label),
                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp),
                        color = LavenderMuted,
                    )
                    Image(
                        bitmap = PixelSprites.pixelStar,
                        contentDescription = null,
                        filterQuality = FilterQuality.None,
                        modifier = Modifier.size(14.dp),
                    )
                    Text(
                        text = stringResource(R.string.rewards_value, rewardStars),
                        style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp),
                        color = StarlightWhite,
                    )
                }
            }
        }
    }
}
