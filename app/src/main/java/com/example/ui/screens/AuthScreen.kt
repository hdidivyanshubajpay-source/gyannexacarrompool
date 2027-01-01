package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import com.example.analytics.AnalyticsHelper
import com.example.auth.attemptAutoSignIn
import com.example.auth.onGoogleSignInClicked
import com.example.ui.components.GyanNexaLogoBadge
import com.example.ui.theme.BrassBright
import com.example.ui.theme.BrassGold
import com.example.ui.theme.EspressoBg
import com.example.ui.theme.FoulRed
import com.example.ui.theme.IvoryCream
import kotlinx.coroutines.delay

/**
 * Carrom Pool-style full-screen Welcome / Login screen with dark wooden & royal-blue styling,
 * centered GyanNexa Carrom logo, brief loading bar, and three glossy action buttons:
 * Continue with Facebook, Continue with Google, and Play as Guest.
 */
@Composable
fun AuthScreen(
    onAuthSuccess: () -> Unit,
    onContinueAsGuest: () -> Unit = onAuthSuccess,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) {
        try {
            CredentialManager.create(context)
        } catch (e: Throwable) {
            e.printStackTrace()
            null
        }
    }

    val loadingProgress = remember { Animatable(0f) }
    var showButtons by remember { mutableStateOf(false) }
    var isGoogleLoading by remember { mutableStateOf(false) }
    var statusMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        AnalyticsHelper.logScreenView(context, "welcome_login")
        // Attempt silent Google sign-in in the background without crashing if Firebase is unconfigured
        if (credentialManager != null) {
            try {
                attemptAutoSignIn(
                    context = context,
                    credentialManager = credentialManager,
                    onAuthSuccess = {
                        AnalyticsHelper.logLogin(context, "google_auto")
                        onAuthSuccess()
                    },
                    onUnauthenticated = { /* Stay on welcome screen */ },
                    scope = scope,
                )
            } catch (e: Throwable) {
                e.printStackTrace()
            }
        }
        loadingProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 1100, easing = FastOutSlowInEasing),
        )
        delay(120L)
        showButtons = true
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(
                        Color(0xFF173D72), // Royal blue center glow
                        Color(0xFF0D2140), // Deep royal navy
                        Color(0xFF1B0F0A), // Dark mahogany wooden vignette
                    ),
                    center = Offset(540f, 680f),
                    radius = 1350f,
                )
            )
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        // Subtle wooden top & bottom trims for authentic Carrom table framing
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(10.dp)
                .align(Alignment.TopCenter)
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(Color(0xFF4B2814), Color(0xFF8A5026), Color(0xFF4B2814))
                    )
                ),
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(10.dp)
                .align(Alignment.BottomCenter)
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(Color(0xFF4B2814), Color(0xFF8A5026), Color(0xFF4B2814))
                    )
                ),
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 440.dp)
                .align(Alignment.Center)
                .padding(horizontal = 24.dp, vertical = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(modifier = Modifier.weight(1f))

            // Centered GyanNexa Carrom emblem
            GyanNexaLogoBadge()
            Spacer(Modifier.height(12.dp))
            Text(
                text = "GyanNexa Carrom",
                fontSize = 24.sp,
                fontWeight = FontWeight.Black,
                color = BrassBright,
                letterSpacing = 0.8.sp,
                textAlign = TextAlign.Center,
            )
            Text(
                text = "Disc Pool • Carrom • Freestyle",
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color(0xFFD6E4FF).copy(alpha = 0.86f),
                textAlign = TextAlign.Center,
            )

            Spacer(modifier = Modifier.weight(1.1f))

            // Smooth loading bar (brief intro)
            if (!showButtons) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "Loading Carrom Board... ${(loadingProgress.value * 100).toInt()}%",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = IvoryCream.copy(alpha = 0.88f),
                    )
                    Spacer(Modifier.height(8.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.84f)
                            .height(14.dp)
                            .clip(RoundedCornerShape(50))
                            .background(Color(0xFF2B180E))
                            .padding(2.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(loadingProgress.value.coerceIn(0.04f, 1f))
                                .clip(RoundedCornerShape(50))
                                .background(
                                    Brush.horizontalGradient(
                                        colors = listOf(Color(0xFFDF9221), Color(0xFFFDE047), Color(0xFFF59E0B))
                                    )
                                ),
                        )
                    }
                    Spacer(Modifier.height(36.dp))
                }
            }

            AnimatedVisibility(
                visible = showButtons,
                enter = fadeIn(tween(380)) + slideInVertically(tween(380)) { it / 3 },
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    if (statusMessage != null) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = FoulRed.copy(alpha = 0.22f),
                            border = BorderStroke(1.dp, FoulRed.copy(alpha = 0.65f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = statusMessage.orEmpty(),
                                fontSize = 12.sp,
                                color = IvoryCream,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                            )
                        }
                    }

                    // 1. Glossy Blue "Continue with Facebook"
                    GlossyWelcomeButton(
                        topColor = Color(0xFF2B88FF),
                        bottomColor = Color(0xFF0E55B8),
                        borderColor = Color(0xFF93C5FD),
                        testTag = "facebook_sign_in_button",
                        enabled = !isGoogleLoading,
                        onClick = {
                            try {
                                AnalyticsHelper.logLogin(context, "facebook_attempt")
                                statusMessage = "Facebook Login setup pending — please tap Continue with Google or Play as Guest."
                            } catch (e: Throwable) {
                                e.printStackTrace()
                                statusMessage = "Facebook Login unavailable right now. Please use Google or Guest."
                            }
                        },
                    ) {
                        FacebookBadgeIcon(modifier = Modifier.size(26.dp))
                        Spacer(Modifier.width(12.dp))
                        Text(
                            text = "Continue with Facebook",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White,
                        )
                    }

                    // 2. Glossy White "Continue with Google"
                    GlossyWelcomeButton(
                        topColor = Color(0xFFFFFFFF),
                        bottomColor = Color(0xFFE2E8F0),
                        borderColor = Color(0xFFCBD5E1),
                        testTag = "google_sign_in_button",
                        enabled = !isGoogleLoading,
                        onClick = {
                            statusMessage = null
                            val cm = credentialManager
                            if (cm == null) {
                                statusMessage = "Google Sign-In unavailable on this device. Tap Play as Guest to play!"
                                return@GlossyWelcomeButton
                            }
                            isGoogleLoading = true
                            try {
                                onGoogleSignInClicked(
                                    context = context,
                                    credentialManager = cm,
                                    onAuthSuccess = {
                                        isGoogleLoading = false
                                        AnalyticsHelper.logLogin(context, "google")
                                        onAuthSuccess()
                                    },
                                    onAuthError = { msg ->
                                        isGoogleLoading = false
                                        statusMessage = msg
                                    },
                                    scope = scope,
                                    onAuthCancelled = {
                                        isGoogleLoading = false
                                    },
                                )
                            } catch (e: Throwable) {
                                e.printStackTrace()
                                isGoogleLoading = false
                                statusMessage = "Google Sign-In unavailable right now. Tap Play as Guest!"
                            }
                        },
                    ) {
                        if (isGoogleLoading) {
                            CircularProgressIndicator(
                                color = Color(0xFF1D4ED8),
                                strokeWidth = 2.5.dp,
                                modifier = Modifier.size(22.dp),
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = "Connecting...",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color(0xFF1E293B),
                            )
                        } else {
                            GoogleBadgeIcon(modifier = Modifier.size(24.dp))
                            Spacer(Modifier.width(12.dp))
                            Text(
                                text = "Continue with Google",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color(0xFF1E293B),
                            )
                        }
                    }

                    // 3. Glossy Gold/Wood "Play as Guest"
                    GlossyWelcomeButton(
                        topColor = Color(0xFFF6C445),
                        bottomColor = Color(0xFFAD6214),
                        borderColor = BrassGold,
                        testTag = "play_as_guest_button",
                        enabled = !isGoogleLoading,
                        onClick = {
                            try {
                                AnalyticsHelper.logLogin(context, "guest")
                            } catch (e: Throwable) {
                                e.printStackTrace()
                            }
                            try {
                                onContinueAsGuest()
                            } catch (e: Throwable) {
                                e.printStackTrace()
                            }
                        },
                    ) {
                        Icon(
                            imageVector = Icons.Filled.SportsEsports,
                            contentDescription = null,
                            tint = EspressoBg,
                            modifier = Modifier.size(22.dp),
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = "Play as Guest",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Black,
                            color = EspressoBg,
                        )
                    }

                    Spacer(Modifier.height(6.dp))
                }
            }
        }
    }
}

@Composable
private fun GlossyWelcomeButton(
    topColor: Color,
    bottomColor: Color,
    borderColor: Color,
    testTag: String,
    enabled: Boolean,
    onClick: () -> Unit,
    content: @Composable () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.5.dp, borderColor.copy(alpha = 0.85f)),
        shadowElevation = 6.dp,
        color = Color.Transparent,
        modifier = Modifier
            .fillMaxWidth()
            .height(54.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(Brush.verticalGradient(listOf(topColor, bottomColor)))
            .clickable(enabled = enabled, onClick = onClick)
            .testTag(testTag),
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            // Top glossy specular highlight
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(20.dp)
                    .align(Alignment.TopCenter)
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.White.copy(alpha = 0.28f), Color.Transparent)
                        )
                    ),
            )
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 18.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                content()
            }
        }
    }
}

@Composable
private fun FacebookBadgeIcon(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .clip(CircleShape)
            .background(Color.White),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = "f",
            fontSize = 20.sp,
            fontWeight = FontWeight.Black,
            color = Color(0xFF1877F2),
            modifier = Modifier.padding(top = 1.dp),
        )
    }
}

@Composable
private fun GoogleBadgeIcon(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val strokeWidth = size.minDimension * 0.20f
        val inset = strokeWidth * 0.6f
        val arcSize = Size(size.width - inset * 2, size.height - inset * 2)
        val topLeft = Offset(inset, inset)
        // Blue
        drawArc(
            color = Color(0xFF4285F4),
            startAngle = -10f,
            sweepAngle = 72f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(strokeWidth, cap = StrokeCap.Butt),
        )
        // Green
        drawArc(
            color = Color(0xFF34A853),
            startAngle = 58f,
            sweepAngle = 92f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(strokeWidth, cap = StrokeCap.Butt),
        )
        // Yellow
        drawArc(
            color = Color(0xFFFBBC05),
            startAngle = 148f,
            sweepAngle = 82f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(strokeWidth, cap = StrokeCap.Butt),
        )
        // Red
        drawArc(
            color = Color(0xFFEA4335),
            startAngle = 228f,
            sweepAngle = 88f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(strokeWidth, cap = StrokeCap.Butt),
        )
        // Horizontal bar of 'G'
        drawLine(
            color = Color(0xFF4285F4),
            start = Offset(size.width * 0.50f, size.height * 0.50f),
            end = Offset(size.width - inset * 0.4f, size.height * 0.50f),
            strokeWidth = strokeWidth,
            cap = StrokeCap.Butt,
        )
    }
}
