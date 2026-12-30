package com.example.data.model

import androidx.annotation.Keep
import androidx.room.Entity
import androidx.room.PrimaryKey

enum class ThemeMode {
    LIGHT, DARK, SYSTEM;

    companion object {
        fun fromRaw(raw: String?): ThemeMode =
            entries.firstOrNull { it.name == raw } ?: SYSTEM
    }
}

enum class AppLanguage {
    ES, EN;

    companion object {
        fun fromRaw(raw: String?): AppLanguage =
            entries.firstOrNull { it.name == raw } ?: ES
    }
}

enum class DocumentCategory(val defaultIssuer: String, val defaultAccent: DocumentAccent) {
    RIF("SENIAT", DocumentAccent.NAVY),
    LICENCIA("INTT", DocumentAccent.INDIGO),
    VEHICULO("INTT", DocumentAccent.SLATE),
    ACADEMICO("SAREN / Universidad", DocumentAccent.EMERALD),
    GREMIAL("MPPS / Colegio Profesional", DocumentAccent.AMBER),
    CEDULA("SAIME", DocumentAccent.NAVY),
    IVSS("IVSS", DocumentAccent.CRIMSON),
    FACTURA("Comercio / Proveedor", DocumentAccent.SLATE),
    OTRO("Entidad Emisora", DocumentAccent.SLATE);

    companion object {
        fun fromRaw(raw: String?): DocumentCategory =
            entries.firstOrNull { it.name == raw } ?: OTRO
    }
}

enum class DocumentAccent {
    NAVY, EMERALD, AMBER, SLATE, CRIMSON, INDIGO;

    companion object {
        fun fromRaw(raw: String?): DocumentAccent =
            entries.firstOrNull { it.name == raw } ?: NAVY
    }
}

enum class PaymentMethodType {
    PAGO_MOVIL, TRANSFERENCIA;

    companion object {
        fun fromRaw(raw: String?): PaymentMethodType =
            entries.firstOrNull { it.name == raw } ?: PAGO_MOVIL
    }
}

enum class PaymentCurrency(val symbol: String) {
    USD("$"), EUR("€"), VES("Bs.");

    companion object {
        fun fromRaw(raw: String?): PaymentCurrency =
            entries.firstOrNull { it.name == raw } ?: USD
    }
}

enum class PaymentStatus {
    PREPARADO, CONFIRMADO;

    companion object {
        fun fromRaw(raw: String?): PaymentStatus =
            entries.firstOrNull { it.name == raw } ?: PREPARADO
    }
}

data class BankInfo(
    val code: String,
    val name: String,
    val smsKeyword: String = "PAGAR"
)

object VenezuelanBanks {
    val list: List<BankInfo> = listOf(
        BankInfo("0102", "Banco de Venezuela"),
        BankInfo("0104", "Venezolano de Crédito"),
        BankInfo("0105", "Mercantil"),
        BankInfo("0108", "Provincial (BBVA)"),
        BankInfo("0114", "Bancaribe"),
        BankInfo("0115", "Banco Exterior"),
        BankInfo("0128", "Banco Caroní"),
        BankInfo("0134", "Banesco"),
        BankInfo("0137", "Banco Sofitasa"),
        BankInfo("0138", "Banco Plaza"),
        BankInfo("0151", "BFC Banco Fondo Común"),
        BankInfo("0156", "100% Banco"),
        BankInfo("0157", "DelSur"),
        BankInfo("0163", "Banco del Tesoro"),
        BankInfo("0166", "Banco Agrícola de Venezuela"),
        BankInfo("0168", "Bancrecer"),
        BankInfo("0169", "Mi Banco"),
        BankInfo("0171", "Banco Activo"),
        BankInfo("0172", "Bancamiga"),
        BankInfo("0174", "Banplus"),
        BankInfo("0175", "Banco Bicentenario"),
        BankInfo("0177", "BANFANB"),
        BankInfo("0178", "N58 Banco Digital"),
        BankInfo("0191", "BNC Banco Nacional de Crédito"),
    )

    fun byCode(code: String): BankInfo =
        list.firstOrNull { it.code == code } ?: BankInfo(code, code)
}

@Keep
@Entity(tableName = "user_profiles")
data class UserProfile(
    @PrimaryKey val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val themeMode: String = ThemeMode.SYSTEM.name,
    val language: String = AppLanguage.ES.name,
    val dynamicColorEnabled: Boolean = false,
    val appLockEnabled: Boolean = true,
    val documentLockDefault: Boolean = true,
    val screenshotProtectionEnabled: Boolean = true,
    val autoSyncBcv: Boolean = true,
    val customBcvUsdRate: Double? = null,
    val customBcvEurRate: Double? = null,
    val pinHash: String? = null,
    val pinSalt: String? = null,
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L,
) {
    val parsedThemeMode: ThemeMode get() = ThemeMode.fromRaw(themeMode)
    val parsedLanguage: AppLanguage get() = AppLanguage.fromRaw(language)
    val hasBackupPin: Boolean get() = !pinHash.isNullOrBlank() && !pinSalt.isNullOrBlank()
}

@Keep
@Entity(tableName = "digital_documents")
data class DigitalDocument(
    @PrimaryKey val id: String = "",
    val userId: String = "",
    val title: String = "",
    val category: String = DocumentCategory.RIF.name,
    val documentNumber: String = "",
    val holderName: String = "",
    val issuer: String = "",
    val issueDate: String = "",
    val expiryDate: String = "",
    val lastUpdatedDate: String = "",
    val verificationUrl: String = "",
    val qrPayload: String = "",
    val notes: String = "",
    val attachmentUri: String? = null,
    val attachmentName: String? = null,
    val attachmentMimeType: String? = null,
    val locked: Boolean = true,
    val accentKey: String = DocumentAccent.NAVY.name,
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L,
) {
    val parsedCategory: DocumentCategory get() = DocumentCategory.fromRaw(category)
    val parsedAccent: DocumentAccent get() = DocumentAccent.fromRaw(accentKey)
    val effectiveUpdateDate: String get() = lastUpdatedDate.ifBlank { expiryDate }
    val effectiveQrPayload: String
        get() = qrPayload.ifBlank {
            verificationUrl.ifBlank {
                val secondaryDate = if (parsedCategory == DocumentCategory.RIF || parsedCategory == DocumentCategory.IVSS) effectiveUpdateDate else expiryDate
                "IDVE|$category|$documentNumber|$holderName|$issuer|$secondaryDate"
            }
        }
}

@Keep
@Entity(tableName = "payment_methods")
data class PaymentMethod(
    @PrimaryKey val id: String = "",
    val userId: String = "",
    val alias: String = "",
    val methodType: String = PaymentMethodType.PAGO_MOVIL.name,
    val bankCode: String = "0134",
    val bankName: String = "Banesco",
    val phoneNumber: String = "",
    val taxId: String = "",
    val accountNumber: String = "",
    val holderName: String = "",
    val primaryMethod: Boolean = false,
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L,
) {
    val parsedType: PaymentMethodType get() = PaymentMethodType.fromRaw(methodType)
}

@Keep
@Entity(tableName = "payment_logs")
data class PaymentLog(
    @PrimaryKey val id: String = "",
    val userId: String = "",
    val concept: String = "",
    val currency: String = PaymentCurrency.USD.name,
    val originalAmount: Double = 0.0,
    val bcvRate: Double = 0.0,
    val amountVes: Double = 0.0,
    val bankCode: String = "",
    val bankName: String = "",
    val reference: String = "",
    val status: String = PaymentStatus.PREPARADO.name,
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L,
) {
    val parsedCurrency: PaymentCurrency get() = PaymentCurrency.fromRaw(currency)
    val parsedStatus: PaymentStatus get() = PaymentStatus.fromRaw(status)
}

enum class ParcelCarrier(
    val displayName: String,
    val shortCode: String,
    val defaultTrackingUrl: String
) {
    MRW("MRW", "MRW", "https://mrwve.com"),
    ZOOM("Zoom", "ZOOM", "https://zoom.red"),
    TEALCA("Tealca", "TEAL", "https://www.tealca.com"),
    DOMESA("Domesa", "DOM", "https://www.portal.domesa.com.ve"),
    LIBERTY_EXPRESS("Liberty Express", "LIB", "https://libertyexpress.com"),
    OTRO("Otra empresa", "ENV", "");

    companion object {
        fun fromRaw(raw: String?): ParcelCarrier =
            entries.firstOrNull { it.name == raw } ?: OTRO
    }
}

enum class ParcelStatus {
    REGISTRADO,
    EN_TRANSITO,
    EN_AGENCIA,
    ENTREGADO,
    NOVEDAD;

    val isActive: Boolean get() = this != ENTREGADO

    companion object {
        fun fromRaw(raw: String?): ParcelStatus =
            entries.firstOrNull { it.name == raw } ?: REGISTRADO
    }
}

val SHIPMENT_REMINDER_INTERVALS_HOURS = listOf(6, 12, 24, 48)

fun sanitizeHttpsUrl(raw: String?): String {
    val trimmed = raw?.trim().orEmpty()
    if (trimmed.isEmpty()) return ""
    return if (trimmed.startsWith("https://", ignoreCase = true) && trimmed.length <= 500 && !trimmed.contains(' ')) {
        trimmed
    } else ""
}

@Keep
@Entity(tableName = "parcel_shipments")
data class ParcelShipment(
    @PrimaryKey val id: String = "",
    val userId: String = "",
    val carrier: String = ParcelCarrier.MRW.name,
    val carrierName: String = ParcelCarrier.MRW.displayName,
    val trackingNumber: String = "",
    val description: String = "",
    val origin: String = "",
    val destination: String = "",
    val status: String = ParcelStatus.REGISTRADO.name,
    val trackingUrl: String = ParcelCarrier.MRW.defaultTrackingUrl,
    val reminderEnabled: Boolean = true,
    val reminderIntervalHours: Int = 12,
    val notes: String = "",
    val lastCheckedAt: Long? = null,
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L,
) {
    val parsedCarrier: ParcelCarrier get() = ParcelCarrier.fromRaw(carrier)
    val parsedStatus: ParcelStatus get() = ParcelStatus.fromRaw(status)
    val effectiveCarrierName: String
        get() = carrierName.ifBlank { parsedCarrier.displayName }
    val effectiveTrackingUrl: String
        get() = sanitizeHttpsUrl(trackingUrl).ifBlank { parsedCarrier.defaultTrackingUrl }
    val isReminderActive: Boolean
        get() = reminderEnabled && parsedStatus.isActive
}
