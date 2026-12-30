package com.example.ui.screens

import com.example.data.firebase.findActivity

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.CurrencyExchange
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockReset
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Pin
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.SubcomposeAsyncImage
import com.example.data.firebase.AuthValidation
import com.example.data.firebase.changeUserPassword
import com.example.data.firebase.sendPasswordResetEmailSafe
import com.example.data.legal.LegalConsentStore
import com.example.data.legal.LegalPolicies
import com.example.data.legal.LegalPolicyType
import com.example.data.model.AppLanguage
import com.example.data.model.ThemeMode
import com.example.data.model.UserProfile
import com.example.data.network.BcvRates
import com.example.ui.components.PinVerificationDialog
import com.example.ui.i18n.*
import com.example.BuildConfig
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.IdgitalNavy
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.VerifiedEmerald
import com.example.ui.theme.WhatsAppGreen
import com.example.util.Formatters
import com.example.util.ShareHelper
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(
    userId: String = "",
    userEmail: String,
    userDisplayName: String,
    userPhotoUrl: String? = null,
    isGoogleUser: Boolean = true,
    hasPasswordProvider: Boolean = false,
    profile: UserProfile?,
    bcvRates: BcvRates,
    onUpdateTheme: (ThemeMode) -> Unit,
    onUpdateLanguage: (AppLanguage) -> Unit,
    onUpdateBooleanSetting: (field: String, value: Boolean) -> Unit,
    onUpdateManualRates: (usd: Double?, eur: Double?) -> Unit,
    onCreateOrChangePin: (String) -> Unit,
    onRemovePin: () -> Unit,
    onSignOut: () -> Unit,
    onShowMessage: (String) -> Unit = {},
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val strings = LocalAppStrings.current
    val activeLang = profile?.parsedLanguage ?: AppLanguage.ES
    val isSpanish = activeLang == AppLanguage.ES

    var showPinDialog by remember { mutableStateOf(false) }
    var showChangePasswordDialog by remember { mutableStateOf(false) }
    var showGooglePasswordInfoDialog by remember { mutableStateOf(false) }
    var isSendingReset by remember { mutableStateOf(false) }
    var activePolicy by remember { mutableStateOf<LegalPolicyType?>(null) }

    var usdInput by remember(profile?.customBcvUsdRate) {
        mutableStateOf(profile?.customBcvUsdRate?.toString().orEmpty())
    }
    var eurInput by remember(profile?.customBcvEurRate) {
        mutableStateOf(profile?.customBcvEurRate?.toString().orEmpty())
    }

    val acceptedDateLabel = remember(userId, activeLang) {
        LegalConsentStore.formattedAcceptedDate(context, userId, activeLang)
    }

    // In-app reader for Legal Policies
    activePolicy?.let { policyType ->
        LegalPolicyViewerScreen(
            initialPolicy = policyType,
            language = activeLang,
            onClose = { activePolicy = null }
        )
        return
    }

    fun triggerPasswordResetEmail() {
        if (userEmail.isBlank() || isSendingReset) return
        isSendingReset = true
        scope.launch {
            val res = sendPasswordResetEmailSafe(userEmail, isSpanish = isSpanish)
            isSendingReset = false
            res.onSuccess {
                onShowMessage(strings.passwordResetSentSuccess)
            }.onFailure { err ->
                onShowMessage(err.message ?: strings.passwordResetSentSuccess)
            }
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWide = maxWidth >= 600.dp

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp)
                .align(Alignment.TopCenter),
            contentPadding = PaddingValues(
                start = if (isWide) 28.dp else 16.dp,
                end = if (isWide) 28.dp else 16.dp,
                top = 12.dp,
                bottom = 36.dp
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Text(
                    text = strings.settingsTitle,
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            // Account Card (Google profile photo + email + password controls + recovery)
            item {
                SettingsSectionCard(
                    icon = Icons.Rounded.AccountCircle,
                    title = strings.sectionAccount
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        val initial = (userDisplayName.firstOrNull() ?: userEmail.firstOrNull() ?: 'I').uppercase()
                        if (!userPhotoUrl.isNullOrBlank()) {
                            SubcomposeAsyncImage(
                                model = userPhotoUrl,
                                contentDescription = userDisplayName.ifBlank { userEmail },
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(CircleShape)
                                    .border(1.5.dp, IdgitalNavy.copy(alpha = 0.25f), CircleShape)
                                    .testTag("settings_account_photo"),
                                error = { SettingsAvatarFallback(initial) },
                                loading = { SettingsAvatarFallback(initial) }
                            )
                        } else {
                            SettingsAvatarFallback(initial)
                        }

                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = userDisplayName.ifBlank { userEmail },
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = userEmail,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.testTag("settings_account_email")
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.VerifiedUser,
                                    contentDescription = null,
                                    tint = VerifiedEmerald,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = if (isGoogleUser) strings.authProviderGoogle else strings.authProviderEmail,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = VerifiedEmerald
                                )
                            }
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    // Email info row
                    AccountInfoRow(
                        icon = Icons.Rounded.Email,
                        label = strings.emailLabel,
                        value = userEmail.ifBlank { "—" }
                    )

                    // Password status row (NEVER shows plaintext password!)
                    AccountInfoRow(
                        icon = Icons.Rounded.Lock,
                        label = strings.passwordLabel,
                        value = "••••••••  ·  " + if (isGoogleUser && !hasPasswordProvider) {
                            strings.passwordManagedByGoogle
                        } else {
                            strings.passwordProtectedMasked
                        }
                    )

                    // Password change + recovery actions (available for BOTH Google and manual accounts)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                if (hasPasswordProvider) {
                                    showChangePasswordDialog = true
                                } else {
                                    showGooglePasswordInfoDialog = true
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("settings_change_password_button"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(
                                text = strings.changePasswordButton,
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        OutlinedButton(
                            onClick = { triggerPasswordResetEmail() },
                            enabled = !isSendingReset && userEmail.isNotBlank(),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("settings_recover_password_button"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            if (isSendingReset) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            } else {
                                Icon(Icons.Rounded.LockReset, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = strings.recoverPasswordButton,
                                    style = MaterialTheme.typography.labelMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    OutlinedButton(
                        onClick = onSignOut,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("settings_sign_out_button"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = AlertCrimson),
                        border = BorderStroke(1.dp, AlertCrimson.copy(alpha = 0.4f))
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(strings.signOut)
                    }
                }
            }

            // Appearance Section
            item {
                val activeTheme = profile?.parsedThemeMode ?: ThemeMode.LIGHT
                SettingsSectionCard(
                    icon = Icons.Rounded.Palette,
                    title = strings.sectionAppearance
                ) {
                    Text(strings.themeModeLabel, style = MaterialTheme.typography.labelLarge)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(
                            ThemeMode.LIGHT to strings.themeLight,
                            ThemeMode.DARK to strings.themeDark,
                            ThemeMode.SYSTEM to strings.themeSystem,
                        ).forEach { (mode, label) ->
                            FilterChip(
                                selected = activeTheme == mode,
                                onClick = { onUpdateTheme(mode) },
                                label = { Text(label, maxLines = 1) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = IdgitalNavy,
                                    selectedLabelColor = Color.White
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("theme_chip_${mode.name}")
                            )
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SettingsToggleRow(
                        title = strings.dynamicColorLabel,
                        subtitle = strings.dynamicColorDesc,
                        checked = profile?.dynamicColorEnabled ?: false,
                        onCheckedChange = { onUpdateBooleanSetting("dynamicColorEnabled", it) }
                    )
                }
            }

            // Language Section
            item {
                SettingsSectionCard(
                    icon = Icons.Rounded.Language,
                    title = strings.sectionLanguage
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        FilterChip(
                            selected = activeLang == AppLanguage.ES,
                            onClick = { onUpdateLanguage(AppLanguage.ES) },
                            label = { Text("Español (VE)") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = IdgitalNavy,
                                selectedLabelColor = Color.White
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("lang_chip_es")
                        )
                        FilterChip(
                            selected = activeLang == AppLanguage.EN,
                            onClick = { onUpdateLanguage(AppLanguage.EN) },
                            label = { Text("English") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = IdgitalNavy,
                                selectedLabelColor = Color.White
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("lang_chip_en")
                        )
                    }
                }
            }

            // Security Section
            item {
                SettingsSectionCard(
                    icon = Icons.Rounded.Security,
                    title = strings.sectionSecurity
                ) {
                    SettingsToggleRow(
                        title = strings.appLockOnLaunch,
                        subtitle = strings.appLockOnLaunchDesc,
                        checked = profile?.appLockEnabled ?: true,
                        onCheckedChange = { onUpdateBooleanSetting("appLockEnabled", it) }
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SettingsToggleRow(
                        title = strings.defaultDocLock,
                        subtitle = strings.defaultDocLockDesc,
                        checked = profile?.documentLockDefault ?: true,
                        onCheckedChange = { onUpdateBooleanSetting("documentLockDefault", it) }
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SettingsToggleRow(
                        title = strings.screenshotProtection,
                        subtitle = strings.screenshotProtectionDesc,
                        checked = profile?.screenshotProtectionEnabled ?: true,
                        onCheckedChange = { onUpdateBooleanSetting("screenshotProtectionEnabled", it) }
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(strings.backupPinLabel, style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = if (profile?.hasBackupPin == true) strings.pinConfigured else strings.pinNotConfigured,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(
                            imageVector = Icons.Rounded.Pin,
                            contentDescription = null,
                            tint = if (profile?.hasBackupPin == true) VerifiedEmerald else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = { showPinDialog = true },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("configure_pin_button"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(if (profile?.hasBackupPin == true) strings.changePin else strings.configurePin, maxLines = 1)
                        }
                        if (profile?.hasBackupPin == true) {
                            OutlinedButton(
                                onClick = onRemovePin,
                                modifier = Modifier.height(48.dp),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text(strings.removePin, maxLines = 1)
                            }
                        }
                    }
                }
            }

            // BCV Exchange Rate Section
            item {
                SettingsSectionCard(
                    icon = Icons.Rounded.CurrencyExchange,
                    title = strings.sectionBcv
                ) {
                    SettingsToggleRow(
                        title = strings.autoSyncBcvLabel,
                        subtitle = "${strings.autoSyncBcvDesc} (${Formatters.formatRate(bcvRates.usdToVes)})",
                        checked = profile?.autoSyncBcv ?: true,
                        onCheckedChange = { onUpdateBooleanSetting("autoSyncBcv", it) }
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = usdInput,
                            onValueChange = { usdInput = it },
                            label = { Text(strings.manualUsdRateLabel) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = eurInput,
                            onValueChange = { eurInput = it },
                            label = { Text(strings.manualEurRateLabel) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = {
                                val u = usdInput.replace(",", ".").toDoubleOrNull()?.takeIf { it > 0.0 }
                                val e = eurInput.replace(",", ".").toDoubleOrNull()?.takeIf { it > 0.0 }
                                onUpdateManualRates(u, e)
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(strings.save)
                        }
                        TextButton(
                            onClick = {
                                usdInput = ""
                                eurInput = ""
                                onUpdateManualRates(null, null)
                            },
                            modifier = Modifier.height(48.dp)
                        ) {
                            Text(strings.resetRates)
                        }
                    }
                }
            }

            // Legal & Policies Section
            item {
                SettingsSectionCard(
                    icon = Icons.Rounded.Gavel,
                    title = strings.sectionLegalPolicies
                ) {
                    if (acceptedDateLabel != null) {
                        Text(
                            text = "${strings.policiesAcceptedLabel}: $acceptedDateLabel (v${LegalPolicies.CURRENT_VERSION})",
                            style = MaterialTheme.typography.labelSmall,
                            color = VerifiedEmerald,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    LegalPolicyNavRow(
                        icon = Icons.Rounded.Description,
                        title = strings.legalTermsShort,
                        tag = "settings_terms_row",
                        onClick = { activePolicy = LegalPolicyType.TERMS }
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    LegalPolicyNavRow(
                        icon = Icons.Rounded.PrivacyTip,
                        title = strings.legalPrivacyShort,
                        tag = "settings_privacy_row",
                        onClick = { activePolicy = LegalPolicyType.PRIVACY }
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    LegalPolicyNavRow(
                        icon = Icons.Rounded.Shield,
                        title = strings.legalDataProtectionShort,
                        tag = "settings_data_protection_row",
                        onClick = { activePolicy = LegalPolicyType.DATA_PROTECTION }
                    )
                }
            }

            // About Section
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    color = IdgitalNavy,
                    shadowElevation = 4.dp
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        com.example.ui.components.IdgitalBrandHeader(
                            subtitle = strings.tagline,
                            isotipoSize = 62.dp,
                            onDarkBackground = true
                        )
                        Text(
                            text = "${strings.versionLabel} ${BuildConfig.VERSION_NAME}",
                            style = MaterialTheme.typography.labelLarge,
                            fontFamily = JetBrainsMono,
                            color = Color.White.copy(alpha = 0.8f),
                            modifier = Modifier.testTag("settings_version_label")
                        )
                        Text("Desarrollado por @webdesing.fersau", color = Color.White)
                        TextButton(onClick = {
                            context.findActivity()?.let {
                                com.example.util.IdMaxUpdates.check(it, manual = true)
                            }
                        }) { Text("Buscar actualizaciones", color = Color(0xFF27E4CB)) }
                        Text(
                            text = strings.privacySummary,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.72f),
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                        Spacer(Modifier.height(2.dp))
                        Button(
                            onClick = {
                                ShareHelper.openWhatsAppSupport(
                                    context = context,
                                    internationalPhoneDigits = "584142576871",
                                    prefilledMessage = strings.supportMessageTemplate.format(BuildConfig.VERSION_NAME),
                                    errorMsg = strings.openLinkError
                                )
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = WhatsAppGreen,
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("settings_support_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Chat,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = strings.supportButtonLabel,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = Color.White.copy(alpha = 0.12f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.24f)),
                            modifier = Modifier
                                .height(48.dp)
                                .clip(RoundedCornerShape(50))
                                .clickable {
                                    ShareHelper.openExternalUrl(
                                        context = context,
                                        url = "https://x.com/gramoscaraballo",
                                        errorMsg = strings.openLinkError
                                    )
                                }
                                .testTag("settings_creator_x_link")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 18.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "${strings.createdByLabel} @gramoscaraballo",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                    contentDescription = "X",
                                    tint = Color.White.copy(alpha = 0.85f),
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showPinDialog) {
        PinVerificationDialog(
            title = strings.createPinTitle,
            isCreating = true,
            onDismiss = { showPinDialog = false },
            onPinSubmitted = { pin ->
                onCreateOrChangePin(pin)
                showPinDialog = false
            }
        )
    }

    if (showChangePasswordDialog) {
        ChangePasswordDialog(
            isSpanish = isSpanish,
            onDismiss = { showChangePasswordDialog = false },
            onSuccess = {
                showChangePasswordDialog = false
                onShowMessage(strings.passwordUpdatedSuccess)
            }
        )
    }

    if (showGooglePasswordInfoDialog) {
        AlertDialog(
            onDismissRequest = { showGooglePasswordInfoDialog = false },
            title = { Text(strings.changePasswordButton) },
            text = { Text(strings.googlePasswordDialogDesc) },
            confirmButton = {
                Button(
                    onClick = {
                        showGooglePasswordInfoDialog = false
                        triggerPasswordResetEmail()
                    }
                ) {
                    Text(strings.recoverPasswordButton)
                }
            },
            dismissButton = {
                TextButton(onClick = { showGooglePasswordInfoDialog = false }) {
                    Text(strings.cancel)
                }
            }
        )
    }
}

@Composable
private fun SettingsAvatarFallback(initial: String) {
    Box(
        modifier = Modifier
            .size(56.dp)
            .clip(CircleShape)
            .background(IdgitalNavy),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = initial,
            style = MaterialTheme.typography.titleLarge,
            color = Color.White,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun AccountInfoRow(
    icon: ImageVector,
    label: String,
    value: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun LegalPolicyNavRow(
    icon: ImageVector,
    title: String,
    tag: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp)
            .testTag(tag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp)
        )
        Text(
            text = title,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.weight(1f)
        )
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun ChangePasswordDialog(
    isSpanish: Boolean,
    onDismiss: () -> Unit,
    onSuccess: () -> Unit
) {
    val strings = LocalAppStrings.current
    val scope = rememberCoroutineScope()
    var currentPwd by remember { mutableStateOf("") }
    var newPwd by remember { mutableStateOf("") }
    var confirmPwd by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var isSaving by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = { if (!isSaving) onDismiss() },
        title = { Text(strings.changePasswordButton) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                errorMsg?.takeIf { it.isNotBlank() }?.let { message ->
                    AuthErrorBanner(message)
                }
                PasswordInputField(
                    value = currentPwd,
                    onValueChange = { currentPwd = it; errorMsg = null },
                    label = strings.currentPasswordLabel,
                    testTag = "change_pwd_current_input"
                )
                PasswordInputField(
                    value = newPwd,
                    onValueChange = { newPwd = it; errorMsg = null },
                    label = strings.newPasswordLabel,
                    testTag = "change_pwd_new_input",
                    supportingText = strings.passwordHint
                )
                PasswordInputField(
                    value = confirmPwd,
                    onValueChange = { confirmPwd = it; errorMsg = null },
                    label = strings.confirmPasswordLabel,
                    testTag = "change_pwd_confirm_input"
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    when {
                        currentPwd.isBlank() -> errorMsg = strings.requiredFieldError
                        !AuthValidation.isStrongEnough(newPwd) -> errorMsg = strings.weakPasswordError
                        newPwd != confirmPwd -> errorMsg = strings.passwordMismatchError
                        else -> {
                            isSaving = true
                            scope.launch {
                                val res = changeUserPassword(currentPwd, newPwd, isSpanish = isSpanish)
                                isSaving = false
                                res.onSuccess { onSuccess() }
                                    .onFailure { err -> errorMsg = err.message }
                            }
                        }
                    }
                },
                enabled = !isSaving,
                modifier = Modifier.testTag("change_pwd_save_button")
            ) {
                if (isSaving) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = Color.White)
                } else {
                    Text(strings.save)
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isSaving) {
                Text(strings.cancel)
            }
        }
    )
}

@Composable
private fun SettingsSectionCard(
    icon: ImageVector,
    title: String,
    content: @Composable () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        tonalElevation = 1.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp)
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            content()
        }
    }
}

@Composable
private fun SettingsToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp)
        ) {
            Text(text = title, style = MaterialTheme.typography.titleSmall)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
