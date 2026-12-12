package com.kriyabreathing.app.data

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.io.File
import java.security.KeyStore
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey

/**
 * Android wiring for [DiaryStore]: the diary file lives in
 * noBackupFilesDir (never included in Auto Backup or device transfer)
 * and the AES-256 key is generated inside the Android Keystore, so it
 * cannot be extracted even from a rooted device backup. No deprecated
 * EncryptedSharedPreferences, no extra dependency.
 */
object AndroidDiaryStore {

    private const val KEY_ALIAS = "kriya_diary_key"

    @Volatile private var cached: DiaryStore? = null

    fun get(context: Context): DiaryStore =
        cached ?: synchronized(this) {
            cached ?: DiaryStore(
                file = File(context.noBackupFilesDir, DiaryStore.FILE_NAME),
                crypto = AesGcmDiaryCrypto { getOrCreateKey() }
            ).also { cached = it }
        }

    private fun getOrCreateKey(): SecretKey {
        val keyStore = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (keyStore.getEntry(KEY_ALIAS, null) as? KeyStore.SecretKeyEntry)?.let {
            return it.secretKey
        }
        val generator = KeyGenerator.getInstance(
            KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore"
        )
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .setRandomizedEncryptionRequired(true)
            .build()
        generator.init(spec)
        return generator.generateKey()
    }
}
