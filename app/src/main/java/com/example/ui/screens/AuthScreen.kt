package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.CurrencyExchange
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.data.firebase.onGoogleSignInClicked
import com.example.data.firebase.registerWithEmail
import com.example.data.firebase.sendPasswordResetEmailSafe
import com.example.data.firebase.signInWithEmail
import com.example.data.legal.LegalConsentStore
import com.example.data.legal.LegalPolicyType
import com.example.data.model.AppLanguage
import com.example.ui.i18n.*
import com.example.ui.theme.IdgitalNavy
import com.example.ui.theme.IdgitalNavySoft
import com.example.ui.theme.IdgitalSlate
import com.example.ui.theme.VerifiedEmerald
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

enum class AuthScreenMode {
    WELCOME,
    LOGIN,
    REGISTER,
    FORGOT_PASSWORD
}

private enum class AuthLoadingSource {
    NONE,
    GOOGLE,
    EMAIL
}

private data class OnboardingSlide(
    val icon: ImageVector,
    val badge: String,
    val title: String,
    val description: String,
    val accent: Color
)

@Composable
fun AuthScreen(
    onAuthSuccess: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val strings = LocalAppStrings.current
    val isSpanish = strings.navHome == "Inicio"
    val language = if (isSpanish) AppLanguage.ES else AppLanguage.EN
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var mode by remember { mutableStateOf(AuthScreenMode.WELCOME) }
    var activePolicy by remember { mutableStateOf<LegalPolicyType?>(null) }

    var emailInput by remember { mutableStateOf("") }
    var loadingSource by remember { mutableStateOf(AuthLoadingSource.NONE) }
    val isLoading = loadingSource != AuthLoadingSource.NONE
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var resetEmailSent by remember { mutableStateOf(false) }

    var policiesAccepted by remember {
        mutableStateOf(LegalConsentStore.hasAcceptedCurrentVersion(context))
    }
    var showConsentError by remember { mutableStateOf(false) }

    // Full-screen in-app reader for Terms, Privacy, and Data Protection
    activePolicy?.let { policyType ->
        LegalPolicyViewerScreen(
            initialPolicy = policyType,
            language = language,
            onClose = { activePolicy = null }
        )
        return
    }

    BackHandler(enabled = mode != AuthScreenMode.WELCOME) {
        errorMessage = null
        resetEmailSent = false
        mode = if (mode == AuthScreenMode.FORGOT_PASSWORD) {
            AuthScreenMode.LOGIN
        } else {
            AuthScreenMode.WELCOME
        }
    }

    fun requirePoliciesAccepted(): Boolean {
        return if (!policiesAccepted) {
            showConsentError = true
            errorMessage = strings.legalConsentRequiredError
            false
        } else {
            showConsentError = false
            true
        }
    }

    fun handleGoogleAuth() {
        if (!requirePoliciesAccepted()) return
        loadingSource = AuthLoadingSource.GOOGLE
        errorMessage = null
        onGoogleSignInClicked(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = {
                LegalConsentStore.recordAcceptance(context, Firebase.auth.currentUser?.uid)
                loadingSource = AuthLoadingSource.NONE
                onAuthSuccess()
            },
            onAuthError = { msg ->
                loadingSource = AuthLoadingSource.NONE
                errorMessage = msg
            },
            scope = scope,
            onAuthCancelled = {
                loadingSource = AuthLoadingSource.NONE
            },
            isSpanish = isSpanish
        )
    }

    fun handleEmailLogin(email: String, password: String) {
        if (!requirePoliciesAccepted()) return
        loadingSource = AuthLoadingSource.EMAIL
        errorMessage = null
        scope.launch {
            val res = signInWithEmail(
                email = email,
                password = password,
                isSpanish = isSpanish,
                operationNotAllowedMsg = strings.emailSignInNotEnabledError
            )
            loadingSource = AuthLoadingSource.NONE
            res.onSuccess {
                LegalConsentStore.recordAcceptance(context, Firebase.auth.currentUser?.uid)
                onAuthSuccess()
            }.onFailure { err ->
                errorMessage = err.message
            }
        }
    }

    fun handleEmailRegister(fullName: String, email: String, password: String) {
        if (!requirePoliciesAccepted()) return
        loadingSource = AuthLoadingSource.EMAIL
        errorMessage = null
        scope.launch {
            val res = registerWithEmail(
                fullName = fullName,
                email = email,
                password = password,
                isSpanish = isSpanish,
                operationNotAllowedMsg = strings.emailSignInNotEnabledError
            )
            loadingSource = AuthLoadingSource.NONE
            res.onSuccess {
                LegalConsentStore.recordAcceptance(context, Firebase.auth.currentUser?.uid)
                onAuthSuccess()
            }.onFailure { err ->
                errorMessage = err.message
            }
        }
    }

    fun handlePasswordReset(email: String) {
        loadingSource = AuthLoadingSource.EMAIL
        errorMessage = null
        resetEmailSent = false
        scope.launch {
            val res = sendPasswordResetEmailSafe(email = email, isSpanish = isSpanish)
            loadingSource = AuthLoadingSource.NONE
            res.onSuccess {
                resetEmailSent = true
            }.onFailure { err ->
                errorMessage = err.message
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF0A162E).copy(alpha = 0.06f), Color.Transparent),
                    center = Offset(size.width * 0.5f, size.height * 0.14f),
                    radius = size.width * 0.9f
                ),
                center = Offset(size.width * 0.5f, size.height * 0.14f),
                radius = size.width * 0.9f
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF059669).copy(alpha = 0.05f), Color.Transparent),
                    center = Offset(size.width * 0.85f, size.height * 0.72f),
                    radius = size.width * 0.7f
                ),
                center = Offset(size.width * 0.85f, size.height * 0.72f),
                radius = size.width * 0.7f
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 500.dp)
                .align(if (mode == AuthScreenMode.WELCOME) Alignment.Center else Alignment.TopCenter)
                .verticalScroll(rememberScrollState())
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            AnimatedContent(
                targetState = mode,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "auth_mode_transition"
            ) { currentMode ->
                when (currentMode) {
                    AuthScreenMode.WELCOME -> AuthWelcomeContent(
                        errorMessage = errorMessage,
                        onOpenLogin = {
                            errorMessage = null
                            showConsentError = false
                            mode = AuthScreenMode.LOGIN
                        },
                        onOpenRegister = {
                            errorMessage = null
                            showConsentError = false
                            mode = AuthScreenMode.REGISTER
                        }
                    )

                    AuthScreenMode.LOGIN -> LoginFormView(
                        email = emailInput,
                        onEmailChange = { emailInput = it },
                        isLoading = loadingSource == AuthLoadingSource.EMAIL,
                        isGoogleLoading = loadingSource == AuthLoadingSource.GOOGLE,
                        errorMessage = errorMessage,
                        policiesAccepted = policiesAccepted,
                        showConsentError = showConsentError,
                        onPoliciesAcceptedChange = {
                            policiesAccepted = it
                            if (it) {
                                showConsentError = false
                                if (errorMessage == strings.legalConsentRequiredError) errorMessage = null
                            }
                        },
                        onOpenPolicy = { activePolicy = it },
                        onBack = {
                            errorMessage = null
                            mode = AuthScreenMode.WELCOME
                        },
                        onSubmitLogin = ::handleEmailLogin,
                        onGoogleSignIn = ::handleGoogleAuth,
                        onGoToForgotPassword = {
                            errorMessage = null
                            resetEmailSent = false
                            mode = AuthScreenMode.FORGOT_PASSWORD
                        },
                        onGoToRegister = {
                            errorMessage = null
                            showConsentError = false
                            mode = AuthScreenMode.REGISTER
                        }
                    )

                    AuthScreenMode.REGISTER -> RegisterFormView(
                        email = emailInput,
                        onEmailChange = { emailInput = it },
                        isLoading = loadingSource == AuthLoadingSource.EMAIL,
                        isGoogleLoading = loadingSource == AuthLoadingSource.GOOGLE,
                        errorMessage = errorMessage,
                        policiesAccepted = policiesAccepted,
                        showConsentError = showConsentError,
                        onPoliciesAcceptedChange = {
                            policiesAccepted = it
                            if (it) {
                                showConsentError = false
                                if (errorMessage == strings.legalConsentRequiredError) errorMessage = null
                            }
                        },
                        onOpenPolicy = { activePolicy = it },
                        onBack = {
                            errorMessage = null
                            mode = AuthScreenMode.WELCOME
                        },
                        onSubmitRegister = ::handleEmailRegister,
                        onGoogleSignIn = ::handleGoogleAuth,
                        onGoToLogin = {
                            errorMessage = null
                            showConsentError = false
                            mode = AuthScreenMode.LOGIN
                        }
                    )

                    AuthScreenMode.FORGOT_PASSWORD -> ForgotPasswordFormView(
                        email = emailInput,
                        onEmailChange = { emailInput = it },
                        isLoading = isLoading,
                        errorMessage = errorMessage,
                        resetEmailSent = resetEmailSent,
                        onBack = {
                            errorMessage = null
                            resetEmailSent = false
                            mode = AuthScreenMode.LOGIN
                        },
                        onSubmitReset = ::handlePasswordReset
                    )
                }
            }
        }
    }
}

@Composable
private fun AuthWelcomeContent(
    errorMessage: String?,
    onOpenLogin: () -> Unit,
    onOpenRegister: () -> Unit
) {
    val strings = LocalAppStrings.current
    val slides = remember(strings) {
        listOf(
            OnboardingSlide(Icons.Rounded.Lock, "MODO AUTORIDAD", strings.authSlide1Title, strings.authSlide1Desc, IdgitalNavy),
            OnboardingSlide(Icons.Rounded.CurrencyExchange, "PAGO MÓVIL · BCV", strings.authSlide2Title, strings.authSlide2Desc, VerifiedEmerald),
            OnboardingSlide(Icons.Rounded.Fingerprint, "GOOGLE & HUELLA", strings.authSlide3Title, strings.authSlide3Desc, IdgitalNavySoft),
        )
    }

    val pagerState = rememberPagerState(pageCount = { slides.size })
    LaunchedEffect(pagerState) {
        while (true) {
            delay(4600)
            val next = (pagerState.currentPage + 1) % slides.size
            pagerState.animateScrollToPage(next)
        }
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Image(
            painter = painterResource(id = R.drawable.ic_idgital_isotipo),
            contentDescription = "idMax",
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxWidth(0.42f)
                .widthIn(max = 152.dp)
                .aspectRatio(377f / 150f)
        )

        Image(
            painter = painterResource(id = R.drawable.img_idgital_wordmark),
            contentDescription = "Identidad Digital Venezolana",
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxWidth(0.68f)
                .widthIn(max = 248.dp)
                .aspectRatio(336f / 81f)
        )

        Text(
            text = strings.tagline,
            fontSize = 14.sp,
            lineHeight = 18.sp,
            fontWeight = FontWeight.Medium,
            color = IdgitalSlate,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 8.dp)
        )

        // Compact layered wallet card preview
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(74.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                modifier = Modifier
                    .width(172.dp)
                    .height(56.dp)
                    .offset(x = (-48).dp, y = 6.dp)
                    .rotate(-7f),
                shape = RoundedCornerShape(14.dp),
                color = VerifiedEmerald,
                shadowElevation = 3.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(Icons.Rounded.AccountBalanceWallet, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                    Text("Pago Móvil", style = MaterialTheme.typography.labelSmall, color = Color.White)
                }
            }
            Surface(
                modifier = Modifier
                    .width(172.dp)
                    .height(56.dp)
                    .offset(x = 48.dp, y = 6.dp)
                    .rotate(7f),
                shape = RoundedCornerShape(14.dp),
                color = Color(0xFF1E293B),
                shadowElevation = 3.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.End
                ) {
                    Text("INTT", style = MaterialTheme.typography.labelSmall, color = Color.White)
                    Spacer(Modifier.width(4.dp))
                    Icon(Icons.Rounded.Badge, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                }
            }
            Surface(
                modifier = Modifier
                    .fillMaxWidth(0.78f)
                    .height(64.dp),
                shape = RoundedCornerShape(16.dp),
                color = IdgitalNavy,
                shadowElevation = 6.dp
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Brush.linearGradient(listOf(IdgitalNavy, IdgitalNavySoft, Color(0xFF1A3363))))
                        .padding(horizontal = 14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(Color.White.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.ReceiptLong, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                            }
                            Column {
                                Text("ID VERIFICABLE", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.72f))
                                Text("RIF · Cédula · Licencia", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = Color.White)
                            }
                        }
                        Icon(Icons.Rounded.Lock, contentDescription = null, tint = Color.White.copy(alpha = 0.85f), modifier = Modifier.size(16.dp))
                    }
                }
            }
        }

        // Compact onboarding pager
        HorizontalPager(state = pagerState, modifier = Modifier.fillMaxWidth()) { page ->
            val slide = slides[page]
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 2.dp),
                shape = RoundedCornerShape(18.dp),
                color = Color(0xFFF8FAFC),
                border = BorderStroke(1.dp, Color(0xFFE2E8F0))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(slide.accent.copy(alpha = 0.12f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(slide.icon, contentDescription = null, tint = slide.accent, modifier = Modifier.size(22.dp))
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        Text(slide.badge, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = slide.accent)
                        Text(slide.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = IdgitalNavy)
                        Text(slide.description, style = MaterialTheme.typography.bodySmall, lineHeight = 15.sp, color = IdgitalSlate, maxLines = 2)
                    }
                }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            repeat(slides.size) { index ->
                val active = pagerState.currentPage == index
                val dotWidth by animateDpAsState(
                    targetValue = if (active) 22.dp else 7.dp,
                    animationSpec = spring(dampingRatio = 0.7f),
                    label = "dot_width"
                )
                Box(
                    modifier = Modifier
                        .height(6.dp)
                        .width(dotWidth)
                        .clip(CircleShape)
                        .background(if (active) IdgitalNavy else Color(0xFFCBD5E1))
                )
            }
        }

        if (!errorMessage.isNullOrBlank()) {
            AuthErrorBanner(errorMessage)
        }

        Spacer(modifier = Modifier.height(4.dp))

        Button(
            onClick = onOpenLogin,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .testTag("welcome_sign_in_button"),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = IdgitalNavy,
                contentColor = Color.White
            )
        ) {
            Text(
                text = strings.signInButton,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            HorizontalDivider(modifier = Modifier.weight(1f), color = Color(0xFFE2E8F0))
            Text(
                text = if (strings.navHome == "Inicio") "O" else "OR",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = IdgitalSlate
            )
            HorizontalDivider(modifier = Modifier.weight(1f), color = Color(0xFFE2E8F0))
        }

        OutlinedButton(
            onClick = onOpenRegister,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .testTag("welcome_register_button"),
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.5.dp, VerifiedEmerald.copy(alpha = 0.7f)),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = VerifiedEmerald)
        ) {
            Text(
                text = strings.createAccountButton,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
        }
    }
}
