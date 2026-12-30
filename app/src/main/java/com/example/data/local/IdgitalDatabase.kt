package com.example.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import com.example.data.model.DigitalDocument
import com.example.data.model.ParcelShipment
import com.example.data.model.PaymentLog
import com.example.data.model.PaymentMethod
import com.example.data.model.UserProfile
import kotlinx.coroutines.flow.Flow

@Dao
interface UserProfileDao {
    @Query("SELECT * FROM user_profiles WHERE id = :userId AND userId = :userId LIMIT 1")
    fun observeProfile(userId: String): Flow<UserProfile?>

    @Query("SELECT * FROM user_profiles WHERE id = :userId AND userId = :userId LIMIT 1")
    suspend fun getProfile(userId: String): UserProfile?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(profile: UserProfile)
}

@Dao
interface DigitalDocumentDao {
    @Query("SELECT * FROM digital_documents WHERE userId = :userId")
    fun observeByUser(userId: String): Flow<List<DigitalDocument>>

    @Query("SELECT * FROM digital_documents WHERE id = :id AND userId = :userId LIMIT 1")
    suspend fun getByIdAndUser(id: String, userId: String): DigitalDocument?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(doc: DigitalDocument)

    @Query("UPDATE digital_documents SET locked = :locked, updatedAt = :updatedAt WHERE id = :id AND userId = :userId")
    suspend fun updateLock(id: String, userId: String, locked: Boolean, updatedAt: Long): Int

    @Query("DELETE FROM digital_documents WHERE id = :id AND userId = :userId")
    suspend fun deleteByIdAndUser(id: String, userId: String): Int
}

@Dao
interface PaymentMethodDao {
    @Query("SELECT * FROM payment_methods WHERE userId = :userId")
    fun observeByUser(userId: String): Flow<List<PaymentMethod>>

    @Query("SELECT * FROM payment_methods WHERE id = :id AND userId = :userId LIMIT 1")
    suspend fun getByIdAndUser(id: String, userId: String): PaymentMethod?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(method: PaymentMethod)

    @Query("DELETE FROM payment_methods WHERE id = :id AND userId = :userId")
    suspend fun deleteByIdAndUser(id: String, userId: String): Int
}

@Dao
interface PaymentLogDao {
    @Query("SELECT * FROM payment_logs WHERE userId = :userId")
    fun observeByUser(userId: String): Flow<List<PaymentLog>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(log: PaymentLog)

    @Query("UPDATE payment_logs SET reference = :reference, status = :status, updatedAt = :updatedAt WHERE id = :id AND userId = :userId")
    suspend fun confirmLog(id: String, userId: String, reference: String, status: String, updatedAt: Long): Int

    @Query("DELETE FROM payment_logs WHERE id = :id AND userId = :userId")
    suspend fun deleteByIdAndUser(id: String, userId: String): Int

    @Query("DELETE FROM payment_logs WHERE userId = :userId")
    suspend fun clearAllByUser(userId: String): Int
}

@Dao
interface ParcelShipmentDao {
    @Query("SELECT * FROM parcel_shipments WHERE userId = :userId")
    fun observeByUser(userId: String): Flow<List<ParcelShipment>>

    @Query("SELECT * FROM parcel_shipments WHERE id = :id AND userId = :userId LIMIT 1")
    suspend fun getByIdAndUser(id: String, userId: String): ParcelShipment?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(shipment: ParcelShipment)

    @Query(
        "UPDATE parcel_shipments " +
            "SET status = :status, lastCheckedAt = :checkedAt, reminderEnabled = :reminderEnabled, updatedAt = :updatedAt " +
            "WHERE id = :id AND userId = :userId"
    )
    suspend fun updateStatus(
        id: String,
        userId: String,
        status: String,
        checkedAt: Long,
        reminderEnabled: Boolean,
        updatedAt: Long
    ): Int

    @Query("UPDATE parcel_shipments SET lastCheckedAt = :checkedAt, updatedAt = :updatedAt WHERE id = :id AND userId = :userId")
    suspend fun markChecked(id: String, userId: String, checkedAt: Long, updatedAt: Long): Int

    @Query("DELETE FROM parcel_shipments WHERE id = :id AND userId = :userId")
    suspend fun deleteByIdAndUser(id: String, userId: String): Int
}

@Database(
    entities = [
        UserProfile::class,
        DigitalDocument::class,
        PaymentMethod::class,
        PaymentLog::class,
        ParcelShipment::class
    ],
    version = 1,
    exportSchema = false
)
abstract class IdgitalDatabase : RoomDatabase() {
    abstract fun userProfileDao(): UserProfileDao
    abstract fun digitalDocumentDao(): DigitalDocumentDao
    abstract fun paymentMethodDao(): PaymentMethodDao
    abstract fun paymentLogDao(): PaymentLogDao
    abstract fun parcelShipmentDao(): ParcelShipmentDao

    companion object {
        private const val DATABASE_NAME = "idve_local_vault.db"

        /**
         * Explicit non-destructive migration registry.
         * Never enable fallbackToDestructiveMigration() so documents, payment logs,
         * attachments, and shipments survive every future app update intact.
         */
        val ALL_MIGRATIONS: Array<Migration> = emptyArray()

        @Volatile
        private var INSTANCE: IdgitalDatabase? = null

        fun getInstance(context: Context): IdgitalDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    IdgitalDatabase::class.java,
                    DATABASE_NAME
                )
                    .openHelperFactory(vaultFactory(context))
                    .addMigrations(*ALL_MIGRATIONS)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}

private fun vaultFactory(context: Context): net.zetetic.database.sqlcipher.SupportOpenHelperFactory {
    System.loadLibrary("sqlcipher")
    val alias = "idmax.room.v1"
    val prefs = context.getSharedPreferences(alias, Context.MODE_PRIVATE)
    val store = java.security.KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
    val cipher = javax.crypto.Cipher.getInstance("AES/GCM/NoPadding")
    val sealedKey = prefs.getString("wrapped", null)
    val passphrase = if (sealedKey == null) {
        check(!context.getDatabasePath("idve_local_vault.db").exists()) { "Falta la clave de idMax" }
        val generator = javax.crypto.KeyGenerator.getInstance("AES", "AndroidKeyStore")
        generator.init(android.security.keystore.KeyGenParameterSpec.Builder(alias,
            android.security.keystore.KeyProperties.PURPOSE_ENCRYPT or
            android.security.keystore.KeyProperties.PURPOSE_DECRYPT)
            .setBlockModes("GCM").setEncryptionPaddings("NoPadding").setKeySize(256).build())
        cipher.init(javax.crypto.Cipher.ENCRYPT_MODE, generator.generateKey())
        val raw = ByteArray(32).also { java.security.SecureRandom().nextBytes(it) }
        val encoded = android.util.Base64.encodeToString(raw, android.util.Base64.NO_WRAP).toByteArray()
        raw.fill(0)
        val encrypted = cipher.doFinal(encoded)
        check(prefs.edit()
            .putString("wrapped", android.util.Base64.encodeToString(encrypted, 2))
            .putString("iv", android.util.Base64.encodeToString(cipher.iv, 2)).commit())
        encoded
    } else {
        val iv = android.util.Base64.decode(checkNotNull(prefs.getString("iv", null)), 2)
        cipher.init(javax.crypto.Cipher.DECRYPT_MODE, checkNotNull(store.getKey(alias, null)),
            javax.crypto.spec.GCMParameterSpec(128, iv))
        cipher.doFinal(android.util.Base64.decode(sealedKey, 2))
    }
    return net.zetetic.database.sqlcipher.SupportOpenHelperFactory(passphrase)
}
