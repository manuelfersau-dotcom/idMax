package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.Backspace
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.DriveEta
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.HealthAndSafety
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.MedicalServices
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Receipt
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.model.DigitalDocument
import com.example.data.model.DocumentAccent
import com.example.data.model.DocumentCategory
import com.example.data.model.PaymentMethod
import com.example.ui.i18n.AppStrings
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.AccentIndigo
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.FacebookBlue
import com.example.ui.theme.IdgitalNavy
import com.example.ui.theme.IdgitalNavySoft
import com.example.ui.theme.IdgitalSlate
import com.example.ui.theme.InstagramPink
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.MessengerBlue
import com.example.ui.theme.TelegramBlue
import com.example.ui.theme.VerifiedEmerald
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.WhatsAppGreen
import com.example.util.QrCodeGenerator
import com.example.util.ShareHelper
import com.example.util.ShareTarget
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

fun DocumentCategory.icon(): ImageVector = when (this) {
    DocumentCategory.RIF -> Icons.Rounded.ReceiptLong
    DocumentCategory.LICENCIA -> Icons.Rounded.DriveEta
    DocumentCategory.VEHICULO -> Icons.Rounded.DirectionsCar
    DocumentCategory.ACADEMICO -> Icons.Rounded.School
    DocumentCategory.GREMIAL -> Icons.Rounded.MedicalServices
    DocumentCategory.CEDULA -> Icons.Rounded.Badge
    DocumentCategory.IVSS -> Icons.Rounded.HealthAndSafety
    DocumentCategory.FACTURA -> Icons.Rounded.Receipt
    DocumentCategory.OTRO -> Icons.Rounded.VerifiedUser
}

fun DocumentCategory.label(strings: AppStrings): String = when (this) {
    DocumentCategory.RIF -> strings.catRif
    DocumentCategory.LICENCIA -> strings.catLicense
    DocumentCategory.VEHICULO -> strings.catVehicle
    DocumentCategory.ACADEMICO -> strings.catAcademic
    DocumentCategory.GREMIAL -> strings.catGuild
    DocumentCategory.CEDULA -> strings.catIdCard
    DocumentCategory.IVSS -> strings.catIvss
    DocumentCategory.FACTURA -> strings.catInvoice
    DocumentCategory.OTRO -> strings.catOther
}

fun DocumentAccent.gradientColors(): Pair<Color, Color> = when (this) {
    DocumentAccent.NAVY -> Color(0xFF0A2463) to Color(0xFF1D4ED8)
    DocumentAccent.EMERALD -> Color(0xFF064E3B) to Color(0xFF059669)
    DocumentAccent.AMBER -> Color(0xFF78350F) to Color(0xFFD97706)
    DocumentAccent.SLATE -> Color(0xFF1E293B) to Color(0xFF475569)
    DocumentAccent.CRIMSON -> Color(0xFF7F1D1D) to Color(0xFFDC2626)
    DocumentAccent.INDIGO -> Color(0xFF312E81) to Color(0xFF4F46E5)
}

@Composable
fun IdgitalIsotipo(
    modifier: Modifier = Modifier,
    size: Dp = 44.dp
) {
    Surface(
        modifier = modifier
            .width(size).height(size),
        shape = RoundedCornerShape(size * 0.24f),
        color = Color.White,
        shadowElevation = 4.dp,
        border = BorderStroke(1.dp, Color(0xFFE2E8F0))
    ) {
        Image(
            painter = painterResource(id = R.drawable.idmax_mark),
            contentDescription = "idMax",
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxSize()
                
        )
    }
}

@Composable
fun IdgitalBrandHeader(
    subtitle: String,
    modifier: Modifier = Modifier,
    isotipoSize: Dp = 84.dp,
    showSubtitle: Boolean = true,
    onDarkBackground: Boolean = false
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        IdgitalIsotipo(size = isotipoSize)

        Text("idMax", style = MaterialTheme.typography.headlineLarge,
            fontWeight = FontWeight.Bold, color = if (onDarkBackground) Color(0xFF27E4CB) else IdgitalNavy)

        if (showSubtitle) {
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
                color = if (onDarkBackground) Color.White.copy(alpha = 0.88f) else IdgitalSlate,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 12.dp)
            )
        }
    }
}

@Composable
fun DocumentCredentialCard(
    document: DigitalDocument,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    showShimmer: Boolean = true,
    onDeleteClick: (() -> Unit)? = null
) {
    val strings = LocalAppStrings.current
    val (startColor, endColor) = document.parsedAccent.gradientColors()

    val shimmerShift = if (showShimmer) {
        val infiniteTransition = rememberInfiniteTransition(label = "card_shimmer")
        infiniteTransition.animateFloat(
            initialValue = -0.5f,
            targetValue = 1.6f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 4800, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "shimmer_x"
        ).value
    } else -1f

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .height(if (compact) 168.dp else 196.dp)
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onClick)
            .testTag("document_card_${document.id}"),
        shape = RoundedCornerShape(22.dp),
        color = startColor,
        shadowElevation = 6.dp
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            // Gradient & subtle security wave graphics
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(startColor, endColor, startColor),
                        start = Offset.Zero,
                        end = Offset(size.width, size.height)
                    )
                )
                drawCircle(
                    color = Color.White.copy(alpha = 0.06f),
                    radius = size.width * 0.42f,
                    center = Offset(size.width * 0.92f, size.height * 0.12f)
                )
                drawCircle(
                    color = Color.White.copy(alpha = 0.04f),
                    radius = size.width * 0.34f,
                    center = Offset(size.width * 0.12f, size.height * 1.05f)
                )
                if (shimmerShift > -0.4f) {
                    val x = size.width * shimmerShift
                    drawRect(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color.White.copy(alpha = 0.09f),
                                Color.Transparent
                            ),
                            start = Offset(x - size.width * 0.25f, 0f),
                            end = Offset(x + size.width * 0.25f, size.height)
                        )
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(18.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Top row: category icon + issuer + lock badge
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        val hasOfficialLogo = resolveEntityLogo(document.parsedCategory, document.issuer) != null
                        EntityLogoBadge(
                            category = document.parsedCategory,
                            issuer = document.issuer,
                            compact = compact,
                            onDarkBackground = true
                        )
                        if (!hasOfficialLogo) {
                            Column {
                                Text(
                                    text = document.issuer.uppercase(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.78f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = document.parsedCategory.label(strings),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.White
                                )
                            }
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (document.locked) Color.White.copy(alpha = 0.18f) else VerifiedEmerald.copy(alpha = 0.28f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = if (document.locked) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                                    contentDescription = if (document.locked) strings.lockedLabel else strings.unlockedLabel,
                                    tint = Color.White,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = if (document.locked) strings.lockedLabel else strings.unlockedLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                    maxLines = 1
                                )
                            }
                        }
                        if (onDeleteClick != null) {
                            IconButton(
                                onClick = onDeleteClick,
                                modifier = Modifier.testTag("delete_document_button_${document.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = strings.deleteDocument,
                                    tint = Color.White.copy(alpha = 0.9f),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }

                // Middle: Title & Masked/Visible Number
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = document.title,
                        style = if (compact) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleLarge,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (document.locked) maskDocumentNumber(document.documentNumber) else document.documentNumber,
                        fontFamily = JetBrainsMono,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = Color.White.copy(alpha = 0.9f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Bottom: holder + QR indicator
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = document.holderName,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.82f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(8.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        val dateText = if (document.parsedCategory == DocumentCategory.RIF || document.parsedCategory == DocumentCategory.IVSS) {
                            document.effectiveUpdateDate.takeIf { it.isNotBlank() }?.let { "${strings.updatedShortLabel} $it" }
                        } else {
                            document.expiryDate.takeIf { it.isNotBlank() }
                        }
                        if (!dateText.isNullOrBlank()) {
                            Text(
                                text = dateText,
                                fontFamily = JetBrainsMono,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.78f)
                            )
                        }
                        Icon(
                            imageVector = Icons.Rounded.QrCode2,
                            contentDescription = "QR",
                            tint = Color.White.copy(alpha = 0.92f),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}

private fun maskDocumentNumber(num: String): String {
    if (num.length <= 4) return num
    val prefix = num.take(2)
    val suffix = num.takeLast(3)
    return "$prefix••••$suffix"
}

@Composable
fun QrCodeImage(
    content: String,
    modifier: Modifier = Modifier,
    size: Dp = 200.dp,
    contentDescription: String = "QR Code"
) {
    val bitmap by produceState<ImageBitmap?>(initialValue = null, key1 = content) {
        value = withContext(Dispatchers.Default) {
            try {
                QrCodeGenerator.renderBitmap(content, sizePx = 640).asImageBitmap()
            } catch (_: Exception) {
                null
            }
        }
    }

    Surface(
        modifier = modifier.size(size),
        shape = RoundedCornerShape(18.dp),
        color = Color.White,
        border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
        shadowElevation = 2.dp
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(10.dp),
            contentAlignment = Alignment.Center
        ) {
            val bmp = bitmap
            if (bmp != null) {
                Image(
                    bitmap = bmp,
                    contentDescription = contentDescription,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Fit
                )
            } else {
                Icon(
                    imageVector = Icons.Rounded.QrCode2,
                    contentDescription = null,
                    tint = IdgitalNavy.copy(alpha = 0.3f),
                    modifier = Modifier.size(64.dp)
                )
            }
        }
    }
}

@Composable
fun EmptyStateCard(
    icon: ImageVector,
    title: String,
    description: String,
    primaryActionLabel: String,
    onPrimaryAction: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String = "empty_state_button"
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(68.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(32.dp)
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(4.dp))
            Button(
                onClick = onPrimaryAction,
                modifier = Modifier
                    .height(50.dp)
                    .testTag(testTag),
                shape = RoundedCornerShape(14.dp),
                contentPadding = PaddingValues(horizontal = 24.dp)
            ) {
                Text(
                    text = primaryActionLabel,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SharePaymentBottomSheet(
    method: PaymentMethod,
    amountVes: Double? = null,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var showQr by remember { mutableStateOf(false) }
    var copiedFeedback by remember { mutableStateOf(false) }

    val formattedText = remember(method, amountVes) {
        ShareHelper.formatPaymentMethodText(method, amountVes)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                BankLogoBadge(
                    bankCode = method.bankCode,
                    bankName = method.bankName,
                    width = 56.dp,
                    height = 38.dp,
                    cornerRadius = 10.dp
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = strings.shareSheetTitle,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${method.alias} · ${method.bankCode} ${method.bankName}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = strings.cancel)
                }
            }

            // Formatted preview card or QR code
            if (showQr) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    QrCodeImage(
                        content = ShareHelper.formatPaymentQrPayload(method, amountVes),
                        size = 190.dp,
                        contentDescription = strings.showPaymentQr
                    )
                    Text(
                        text = "${method.bankCode} · ${method.phoneNumber.ifBlank { method.accountNumber }} · ${method.taxId}",
                        fontFamily = JetBrainsMono,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Text(
                        text = formattedText,
                        fontFamily = JetBrainsMono,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }

            // Emphasis on social messaging share buttons — ALL HORIZONTAL, respecting margins!
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ShareChannelButton(
                    label = strings.shareViaWhatsApp,
                    accent = WhatsAppGreen,
                    onClick = {
                        ShareHelper.shareText(context, formattedText, ShareTarget.WHATSAPP, strings.appNotInstalledFallback)
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("share_whatsapp_button")
                )
                ShareChannelButton(
                    label = strings.shareViaTelegram,
                    accent = TelegramBlue,
                    onClick = {
                        ShareHelper.shareText(context, formattedText, ShareTarget.TELEGRAM, strings.appNotInstalledFallback)
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("share_telegram_button")
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ShareChannelButton(
                    label = strings.shareViaInstagram,
                    accent = InstagramPink,
                    onClick = {
                        ShareHelper.copyToClipboard(context, "Pago Móvil", formattedText, strings.copied)
                        ShareHelper.shareText(context, formattedText, ShareTarget.INSTAGRAM, strings.appNotInstalledFallback)
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("share_instagram_button")
                )
                ShareChannelButton(
                    label = strings.shareViaFacebook,
                    accent = FacebookBlue,
                    onClick = {
                        ShareHelper.shareText(context, formattedText, ShareTarget.FACEBOOK, strings.appNotInstalledFallback)
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("share_facebook_button")
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ShareChannelButton(
                    label = strings.shareViaMessenger,
                    accent = MessengerBlue,
                    onClick = {
                        ShareHelper.shareText(context, formattedText, ShareTarget.MESSENGER, strings.appNotInstalledFallback)
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("share_messenger_button")
                )
                ShareChannelButton(
                    label = strings.shareViaMore,
                    accent = IdgitalNavy,
                    onClick = {
                        ShareHelper.shareText(context, formattedText, ShareTarget.GENERIC, strings.appNotInstalledFallback)
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("share_more_button")
                )
            }

            // Copy & QR buttons (horizontal)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FilledTonalButton(
                    onClick = {
                        ShareHelper.copyToClipboard(context, method.alias, formattedText, strings.copied)
                        copiedFeedback = true
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("copy_payment_all_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(
                        imageVector = if (copiedFeedback) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (copiedFeedback) strings.copied else strings.copyAllFormatted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                OutlinedButton(
                    onClick = { showQr = !showQr },
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("toggle_payment_qr_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.QrCode2,
                        contentDescription = strings.showPaymentQr,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(text = if (showQr) "Texto" else "QR", maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun ShareChannelButton(
    label: String,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .height(50.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = accent.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(accent),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Send,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(15.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun PinVerificationDialog(
    title: String,
    subtitle: String? = null,
    isCreating: Boolean = false,
    errorMessage: String? = null,
    onDismiss: () -> Unit,
    onPinSubmitted: (String) -> Unit
) {
    val strings = LocalAppStrings.current
    var pin by remember { mutableStateOf("") }
    var firstPin by remember { mutableStateOf<String?>(null) }
    var localError by remember(errorMessage) { mutableStateOf(errorMessage) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp),
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(54.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(26.dp)
                    )
                }

                Text(
                    text = if (isCreating && firstPin != null) strings.confirmPinTitle else title,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }

                // 4-digit PIN dots
                Row(
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier.padding(vertical = 8.dp)
                ) {
                    repeat(4) { idx ->
                        val filled = idx < pin.length
                        Box(
                            modifier = Modifier
                                .size(18.dp)
                                .clip(CircleShape)
                                .background(
                                    if (filled) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.outlineVariant
                                )
                        )
                    }
                }

                localError?.takeIf { it.isNotBlank() }?.let { errText ->
                    Text(
                        text = errText,
                        style = MaterialTheme.typography.bodySmall,
                        color = AlertCrimson,
                        textAlign = TextAlign.Center
                    )
                }

                // Numeric keypad
                val rows = listOf(
                    listOf("1", "2", "3"),
                    listOf("4", "5", "6"),
                    listOf("7", "8", "9"),
                    listOf("", "0", "DEL")
                )
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    rows.forEach { row ->
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            row.forEach { key ->
                                when (key) {
                                    "" -> Spacer(Modifier.size(64.dp))
                                    "DEL" -> IconButton(
                                        onClick = {
                                            if (pin.isNotEmpty()) pin = pin.dropLast(1)
                                            localError = null
                                        },
                                        modifier = Modifier.size(64.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Backspace,
                                            contentDescription = "Delete",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    else -> Surface(
                                        modifier = Modifier
                                            .size(64.dp)
                                            .clip(CircleShape)
                                            .clickable {
                                                if (pin.length < 4) {
                                                    pin += key
                                                    localError = null
                                                    if (pin.length == 4) {
                                                        if (isCreating && firstPin == null) {
                                                            firstPin = pin
                                                            pin = ""
                                                        } else if (isCreating && firstPin != pin) {
                                                            localError = strings.pinMismatch
                                                            firstPin = null
                                                            pin = ""
                                                        } else {
                                                            onPinSubmitted(pin)
                                                            pin = ""
                                                        }
                                                    }
                                                }
                                            },
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.surfaceVariant
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = key,
                                                fontFamily = JetBrainsMono,
                                                style = MaterialTheme.typography.titleLarge,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.height(48.dp)
                ) {
                    Text(strings.cancel)
                }
            }
        }
    }
}

@Composable
fun UnlockActionSheetDialog(
    document: DigitalDocument,
    onDismiss: () -> Unit,
    onOpenPrivate: () -> Unit,
    onOpenAuthorityMode: () -> Unit,
    onDeleteClick: (() -> Unit)? = null
) {
    val strings = LocalAppStrings.current
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    EntityLogoBadge(
                        category = document.parsedCategory,
                        issuer = document.issuer,
                        compact = true,
                        onDarkBackground = false
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = document.title,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = document.issuer,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Text(
                    text = strings.verifyIdentityFirst,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Button(
                    onClick = onOpenAuthorityMode,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("open_authority_mode_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = IdgitalNavy,
                        contentColor = Color.White
                    )
                ) {
                    Icon(Icons.Rounded.VerifiedUser, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(strings.openAuthorityMode, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }

                OutlinedButton(
                    onClick = onOpenPrivate,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("open_private_mode_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Rounded.Fingerprint, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(strings.openPrivate, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (onDeleteClick != null) {
                        TextButton(
                            onClick = onDeleteClick,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("unlock_dialog_delete_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = null,
                                tint = AlertCrimson,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(strings.delete, color = AlertCrimson, maxLines = 1)
                        }
                    }
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Text(strings.cancel, maxLines = 1)
                    }
                }
            }
        }
    }
}
