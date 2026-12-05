package com.example.ui.auth

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.auth.attemptAutoSignIn
import com.example.auth.onGoogleSignInClicked
import com.example.game.PixelSprites
import com.example.game.QuestWorldCanvas
import com.example.game.QuestWorldSimulation
import com.example.ui.theme.ErrorCoral
import com.example.ui.theme.LavenderBorder
import com.example.ui.theme.LavenderMuted
import com.example.ui.theme.PlayerOneBorder
import com.example.ui.theme.PlayerOnePink
import com.example.ui.theme.PlayerTwoBorder
import com.example.ui.theme.QuestGold
import com.example.ui.theme.StarlightWhite
import com.example.ui.theme.TwilightDeep
import com.example.ui.theme.TwilightPanelBg

/**
 * Dreamy twilight pixel-art sign-in gate showcasing the live floating sky island world
 * behind a cozy translucent glass card with Jetpack Credential Manager Google Sign-In.
 */
@Composable
fun AuthScreen(
    onAuthSuccess: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var isLoading by remember { mutableStateOf(false) }
    var isCheckingAuto by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val previewSim = remember { QuestWorldSimulation() }
    var frameTick by remember { mutableLongStateOf(0L) }

    // Gentle live animation for the background twilight world
    LaunchedEffect(Unit) {
        var lastNs = withFrameNanos { it }
        while (true) {
            val now = withFrameNanos { it }
            val dt = ((now - lastNs) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
            lastNs = now
            previewSim.worldTime += dt
            frameTick++
        }
    }

    // Attempt silent startup auto sign-in (single GetGoogleIdOption per request)
    LaunchedEffect(Unit) {
        attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = {
                isCheckingAuto = false
                onAuthSuccess()
            },
            onUnauthenticated = {
                isCheckingAuto = false
            },
            scope = scope,
        )
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Live scenic pixel-art twilight sky, floating islands, castle, and P1/P2 sprites
        QuestWorldCanvas(
            simulation = previewSim,
            frameTick = frameTick,
            collectedCoins = emptySet(),
            completedTaskCount = 2,
            goalCount = 5,
            activeControlIsP1 = true,
            modifier = Modifier.fillMaxSize(),
        )

        // Centered cozy twilight sign-in card
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            TwilightDeep.copy(alpha = 0.58f),
                            TwilightDeep.copy(alpha = 0.25f),
                        )
                    )
                )
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(16.dp),
            contentAlignment = Alignment.Center,
        ) {
            Surface(
                modifier = Modifier.widthIn(max = 420.dp),
                shape = RoundedCornerShape(22.dp),
                color = TwilightPanelBg,
                border = BorderStroke(1.6.dp, LavenderBorder),
                shadowElevation = 12.dp,
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    // Paired P1 & P2 pixel avatar emblems + golden star
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_avatar_you_1796454731424),
                            contentDescription = stringResource(R.string.cd_avatar_you),
                            modifier = Modifier
                                .size(50.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .border(2.dp, PlayerOneBorder, RoundedCornerShape(12.dp)),
                        )
                        Image(
                            bitmap = PixelSprites.pixelStar,
                            contentDescription = null,
                            filterQuality = FilterQuality.None,
                            modifier = Modifier.size(30.dp),
                        )
                        Image(
                            painter = painterResource(id = R.drawable.img_avatar_friend_1796454732840),
                            contentDescription = stringResource(R.string.cd_avatar_friend),
                            modifier = Modifier
                                .size(50.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .border(2.dp, PlayerTwoBorder, RoundedCornerShape(12.dp)),
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = stringResource(R.string.daily_quest_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = StarlightWhite,
                        fontWeight = FontWeight.Bold,
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    Text(
                        text = stringResource(R.string.auth_tagline),
                        style = MaterialTheme.typography.bodyMedium,
                        color = LavenderMuted,
                        textAlign = TextAlign.Center,
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    Button(
                        onClick = {
                            errorMessage = null
                            isLoading = true
                            onGoogleSignInClicked(
                                context = context,
                                credentialManager = credentialManager,
                                onAuthSuccess = {
                                    isLoading = false
                                    onAuthSuccess()
                                },
                                onAuthError = { msg ->
                                    isLoading = false
                                    errorMessage = msg
                                },
                                scope = scope,
                                onAuthCancelled = {
                                    isLoading = false
                                },
                            )
                        },
                        enabled = !isLoading,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = StarlightWhite,
                            contentColor = TwilightDeep,
                            disabledContainerColor = StarlightWhite.copy(alpha = 0.7f),
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("google_sign_in_button"),
                    ) {
                        if (isLoading || isCheckingAuto) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = PlayerOnePink,
                                strokeWidth = 2.4.dp,
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = stringResource(R.string.auth_signing_in),
                                style = MaterialTheme.typography.labelLarge,
                                color = TwilightDeep,
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.AccountCircle,
                                contentDescription = null,
                                tint = TwilightDeep,
                                modifier = Modifier.size(22.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.auth_sign_in_google),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }

                    if (!errorMessage.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = errorMessage!!,
                            style = MaterialTheme.typography.bodySmall,
                            color = ErrorCoral,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.testTag("auth_error_text"),
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Image(
                            bitmap = PixelSprites.pixelStar,
                            contentDescription = null,
                            filterQuality = FilterQuality.None,
                            modifier = Modifier.size(12.dp),
                        )
                        Text(
                            text = stringResource(R.string.auth_sync_note),
                            style = MaterialTheme.typography.bodySmall,
                            color = QuestGold.copy(alpha = 0.92f),
                        )
                    }
                }
            }
        }
    }
}
