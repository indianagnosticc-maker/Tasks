package com.example.ui.quest

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.R
import com.example.data.PlayerSlot
import com.example.data.QuestTask
import com.example.game.PixelSprites
import com.example.ui.theme.ErrorCoral
import com.example.ui.theme.LavenderBorder
import com.example.ui.theme.LavenderBorderSoft
import com.example.ui.theme.LavenderDivider
import com.example.ui.theme.LavenderMuted
import com.example.ui.theme.MintComplete
import com.example.ui.theme.PlayerOnePink
import com.example.ui.theme.PlayerTwoBlue
import com.example.ui.theme.QuestGold
import com.example.ui.theme.QuestGoldBright
import com.example.ui.theme.StarlightWhite
import com.example.ui.theme.TwilightDeep
import com.example.ui.theme.TwilightPanelBgSolid
import com.example.ui.theme.TwilightPanelDark

@Composable
private fun TwilightDialogCard(
    onDismiss: () -> Unit,
    borderColor: androidx.compose.ui.graphics.Color = LavenderBorder,
    content: @Composable () -> Unit,
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .widthIn(min = 280.dp, max = 440.dp)
                .fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            color = TwilightPanelBgSolid,
            border = BorderStroke(1.6.dp, borderColor),
            shadowElevation = 16.dp,
        ) {
            Box(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp)
            ) {
                content()
            }
        }
    }
}

/**
 * Co-op Friend dialog: share 6-char room code, join a friend's room over Firestore,
 * or toggle solo Pass & Play control between P1 (You) and P2 (Friend).
 */
@Composable
fun CoopFriendDialog(
    session: QuestSessionData,
    soloSlot: PlayerSlot,
    isHost: Boolean,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onCodeCopied: (String) -> Unit,
    onJoinRoom: (String) -> Unit,
    onStartOwnRoom: () -> Unit,
    onSelectSoloSlot: (PlayerSlot) -> Unit,
) {
    val clipboard = LocalClipboardManager.current
    var joinInput by remember { mutableStateOf("") }
    val room = session.room

    TwilightDialogCard(onDismiss = onDismiss, borderColor = PlayerTwoBlue) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(Icons.Rounded.Group, contentDescription = null, tint = PlayerTwoBlue)
                Text(
                    text = stringResource(R.string.coop_dialog_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = StarlightWhite,
                )
            }

            // Connection status badge
            val statusColor = if (room.hasJoinedFriend) MintComplete else QuestGold
            Text(
                text = if (room.hasJoinedFriend) {
                    val partner = if (isHost) room.guestName else room.hostName
                    stringResource(R.string.coop_connected_status, partner)
                } else {
                    stringResource(R.string.coop_waiting_status)
                },
                style = MaterialTheme.typography.labelLarge,
                color = statusColor,
            )

            // Shareable 6-char room code box
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(TwilightPanelDark)
                    .border(1.dp, LavenderBorderSoft, RoundedCornerShape(12.dp))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = stringResource(R.string.coop_room_code_label),
                    style = MaterialTheme.typography.bodySmall,
                    color = LavenderMuted,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = room.id,
                        style = MaterialTheme.typography.headlineMedium.copy(
                            letterSpacing = 4.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = QuestGoldBright,
                        modifier = Modifier.testTag("room_code_display"),
                    )
                    Button(
                        onClick = {
                            clipboard.setText(AnnotatedString(room.id))
                            onCodeCopied(room.id)
                        },
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = PlayerTwoBlue,
                            contentColor = TwilightDeep,
                        ),
                        modifier = Modifier.testTag("copy_room_code_button"),
                    ) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(5.dp))
                        Text(stringResource(R.string.coop_copy_code), style = MaterialTheme.typography.labelMedium)
                    }
                }
                Text(
                    text = stringResource(R.string.coop_share_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = LavenderMuted,
                )
            }

            // Solo Pass & Play toggle when no remote friend has joined yet
            if (!room.hasJoinedFriend) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = stringResource(R.string.coop_pass_play_title),
                        style = MaterialTheme.typography.titleSmall,
                        color = StarlightWhite,
                    )
                    Text(
                        text = stringResource(R.string.coop_pass_play_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = LavenderMuted,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = soloSlot == PlayerSlot.P1_HOST,
                            onClick = { onSelectSoloSlot(PlayerSlot.P1_HOST) },
                            label = { Text(stringResource(R.string.coop_control_p1)) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = PlayerOnePink.copy(alpha = 0.28f),
                                selectedLabelColor = StarlightWhite,
                            ),
                            modifier = Modifier.testTag("select_p1_chip"),
                        )
                        FilterChip(
                            selected = soloSlot == PlayerSlot.P2_GUEST,
                            onClick = { onSelectSoloSlot(PlayerSlot.P2_GUEST) },
                            label = { Text(stringResource(R.string.coop_control_p2)) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = PlayerTwoBlue.copy(alpha = 0.28f),
                                selectedLabelColor = StarlightWhite,
                            ),
                            modifier = Modifier.testTag("select_p2_chip"),
                        )
                    }
                }
            }

            HorizontalDivider(color = LavenderDivider)

            // Join another friend's room by code
            Text(
                text = stringResource(R.string.coop_join_label),
                style = MaterialTheme.typography.titleSmall,
                color = StarlightWhite,
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = joinInput,
                    onValueChange = { raw ->
                        joinInput = raw.uppercase().filter { it.isLetterOrDigit() }.take(6)
                    },
                    placeholder = { Text(stringResource(R.string.coop_join_placeholder), color = LavenderMuted) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = PlayerTwoBlue,
                        unfocusedBorderColor = LavenderBorderSoft,
                        focusedTextColor = StarlightWhite,
                        unfocusedTextColor = StarlightWhite,
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("join_room_code_input"),
                )
                Button(
                    onClick = { onJoinRoom(joinInput) },
                    enabled = joinInput.length == 6 && !isBusy,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PlayerOnePink,
                        contentColor = TwilightDeep,
                    ),
                    modifier = Modifier
                        .height(50.dp)
                        .testTag("join_room_submit_button"),
                ) {
                    Text(stringResource(R.string.coop_join_button))
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (!isHost || room.hasJoinedFriend) {
                    TextButton(
                        onClick = onStartOwnRoom,
                        enabled = !isBusy,
                        modifier = Modifier.testTag("start_own_room_button"),
                    ) {
                        Text(stringResource(R.string.coop_new_room_button), color = QuestGold)
                    }
                } else {
                    Spacer(Modifier.width(1.dp))
                }
                TextButton(onClick = onDismiss) {
                    Text(stringResource(R.string.menu_close), color = LavenderMuted)
                }
            }
        }
    }
}

/**
 * Quest Hub Menu dialog (opened by tapping top-left Daily Quest card or You card):
 * shows total earned stars, completed quest count, Add/Delete custom tasks (host), and Sign Out.
 */
@Composable
fun QuestMenuDialog(
    session: QuestSessionData,
    isHost: Boolean,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onAddCustomTask: (String, Long) -> Unit,
    onDeleteCustomTask: (QuestTask) -> Unit,
    onSignOut: () -> Unit,
) {
    var taskTitle by remember { mutableStateOf("") }
    var selectedReward by remember { mutableLongStateOf(10L) }
    val customTasks = session.tasks.filter { it.id.startsWith("custom_") }

    TwilightDialogCard(onDismiss = onDismiss, borderColor = PlayerOnePink) {
        Column(verticalArrangement = Arrangement.spacedBy(11.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Image(
                    bitmap = PixelSprites.pixelCalendar,
                    contentDescription = null,
                    filterQuality = FilterQuality.None,
                    modifier = Modifier.size(24.dp),
                )
                Text(
                    text = stringResource(R.string.menu_dialog_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = StarlightWhite,
                )
            }

            // Stats summary row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(TwilightPanelDark)
                    .border(1.dp, LavenderBorderSoft, RoundedCornerShape(12.dp))
                    .padding(12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Image(
                        bitmap = PixelSprites.pixelStar,
                        contentDescription = null,
                        filterQuality = FilterQuality.None,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = stringResource(R.string.menu_total_stars, session.profile.totalStars.toInt()),
                        style = MaterialTheme.typography.labelLarge,
                        color = QuestGoldBright,
                    )
                }
                Text(
                    text = stringResource(R.string.menu_quests_done, session.profile.questsCompleted.toInt()),
                    style = MaterialTheme.typography.labelLarge,
                    color = MintComplete,
                )
            }

            if (isHost) {
                HorizontalDivider(color = LavenderDivider)
                Text(
                    text = stringResource(R.string.menu_add_task_title),
                    style = MaterialTheme.typography.titleSmall,
                    color = StarlightWhite,
                )
                OutlinedTextField(
                    value = taskTitle,
                    onValueChange = { if (it.length <= 60) taskTitle = it },
                    placeholder = { Text(stringResource(R.string.menu_task_name_hint), color = LavenderMuted) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = PlayerOnePink,
                        unfocusedBorderColor = LavenderBorderSoft,
                        focusedTextColor = StarlightWhite,
                        unfocusedTextColor = StarlightWhite,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("custom_task_title_input"),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(5L, 10L, 15L, 20L).forEach { reward ->
                            FilterChip(
                                selected = selectedReward == reward,
                                onClick = { selectedReward = reward },
                                label = { Text("+$reward★", fontSize = 11.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = QuestGold.copy(alpha = 0.28f),
                                    selectedLabelColor = QuestGoldBright,
                                ),
                            )
                        }
                    }
                    Button(
                        onClick = {
                            val clean = taskTitle.trim()
                            if (clean.isNotEmpty()) {
                                onAddCustomTask(clean, selectedReward)
                                taskTitle = ""
                            }
                        },
                        enabled = taskTitle.isNotBlank() && session.tasks.size < 12 && !isBusy,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = PlayerOnePink,
                            contentColor = TwilightDeep,
                        ),
                        modifier = Modifier.testTag("add_custom_task_button"),
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(3.dp))
                        Text(stringResource(R.string.menu_add_task_button), style = MaterialTheme.typography.labelMedium)
                    }
                }

                if (customTasks.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        customTasks.forEach { t ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(TwilightPanelDark)
                                    .padding(start = 10.dp, end = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "${t.title} (+${t.starReward}★)",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = StarlightWhite,
                                    modifier = Modifier.weight(1f),
                                )
                                IconButton(onClick = { onDeleteCustomTask(t) }) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = stringResource(R.string.cd_delete_task),
                                        tint = ErrorCoral,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = LavenderDivider)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedButton(
                    onClick = onSignOut,
                    border = BorderStroke(1.dp, ErrorCoral.copy(alpha = 0.7f)),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.testTag("sign_out_button"),
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, tint = ErrorCoral, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.menu_sign_out), color = ErrorCoral)
                }
                TextButton(onClick = onDismiss) {
                    Text(stringResource(R.string.menu_close), color = StarlightWhite)
                }
            }
        }
    }
}

@Composable
fun ResetQuestDialog(
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onConfirmReset: () -> Unit,
) {
    TwilightDialogCard(onDismiss = onDismiss) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.Refresh, contentDescription = null, tint = QuestGold)
                Text(stringResource(R.string.reset_dialog_title), style = MaterialTheme.typography.titleLarge, color = StarlightWhite)
            }
            Text(stringResource(R.string.reset_dialog_body), style = MaterialTheme.typography.bodyMedium, color = LavenderMuted)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(onClick = onDismiss) {
                    Text(stringResource(R.string.cancel), color = LavenderMuted)
                }
                Spacer(Modifier.width(8.dp))
                Button(
                    onClick = onConfirmReset,
                    enabled = !isBusy,
                    colors = ButtonDefaults.buttonColors(containerColor = QuestGold, contentColor = TwilightDeep),
                    modifier = Modifier.testTag("confirm_reset_button"),
                ) {
                    Text(stringResource(R.string.reset_confirm), fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun VictoryRewardDialog(
    partnerName: String,
    rewardStars: Int,
    alreadyClaimed: Boolean,
    isHost: Boolean,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onClaim: () -> Unit,
    onStartNewDay: () -> Unit,
) {
    TwilightDialogCard(onDismiss = onDismiss, borderColor = QuestGold) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Image(bitmap = PixelSprites.pixelStar, contentDescription = null, filterQuality = FilterQuality.None, modifier = Modifier.size(26.dp))
                Image(bitmap = PixelSprites.pixelGift, contentDescription = null, filterQuality = FilterQuality.None, modifier = Modifier.size(38.dp))
                Image(bitmap = PixelSprites.pixelStar, contentDescription = null, filterQuality = FilterQuality.None, modifier = Modifier.size(26.dp))
            }
            Text(
                text = stringResource(R.string.victory_title),
                style = MaterialTheme.typography.headlineMedium,
                color = QuestGoldBright,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = stringResource(R.string.victory_body, partnerName),
                style = MaterialTheme.typography.bodyMedium,
                color = StarlightWhite,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(2.dp))
            if (!alreadyClaimed) {
                Button(
                    onClick = onClaim,
                    enabled = !isBusy,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = QuestGold, contentColor = TwilightDeep),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("claim_reward_confirm_button"),
                ) {
                    Text(
                        text = stringResource(R.string.victory_claim_button, rewardStars),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                    )
                }
            } else {
                Text(
                    text = stringResource(R.string.victory_already_claimed),
                    style = MaterialTheme.typography.labelLarge,
                    color = MintComplete,
                )
                if (isHost) {
                    Button(
                        onClick = onStartNewDay,
                        enabled = !isBusy,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = PlayerOnePink, contentColor = TwilightDeep),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(stringResource(R.string.victory_play_again), fontWeight = FontWeight.Bold)
                    }
                }
            }
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.menu_close), color = LavenderMuted)
            }
        }
    }
}

@Composable
fun RewardsInfoDialog(
    completedCount: Int,
    goalCount: Int,
    rewardStars: Int,
    onDismiss: () -> Unit,
) {
    TwilightDialogCard(onDismiss = onDismiss, borderColor = QuestGold.copy(alpha = 0.8f)) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Image(
                bitmap = PixelSprites.pixelGift,
                contentDescription = null,
                filterQuality = FilterQuality.None,
                modifier = Modifier.size(36.dp),
            )
            Text(
                text = stringResource(R.string.rewards_info_title),
                style = MaterialTheme.typography.titleLarge,
                color = QuestGoldBright,
            )
            Text(
                text = stringResource(R.string.rewards_info_body, goalCount, completedCount, rewardStars),
                style = MaterialTheme.typography.bodyMedium,
                color = StarlightWhite,
                textAlign = TextAlign.Center,
            )
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.menu_close), color = QuestGold)
            }
        }
    }
}
