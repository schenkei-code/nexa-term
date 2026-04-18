package de.schenkei.mobileterminal.data

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey

/**
 * Gekapselter Zugriff auf verschluesselte Prefs fuer Private-Key-Material
 * und Passphrases. Gebacken durch Keystore/StrongBox.
 */
class EncryptedKeyStore(context: Context) {

    private val prefs: SharedPreferences = EncryptedSharedPreferences.create(
        context,
        "encrypted_keys",
        MasterKey.Builder(context)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .setRequestStrongBoxBacked(true)
            .build(),
        EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
        EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM,
    )

    fun storePrivateKey(id: String, pemContent: String) {
        prefs.edit().putString("key.$id.pem", pemContent).apply()
    }

    fun loadPrivateKey(id: String): String? = prefs.getString("key.$id.pem", null)

    fun storePassphrase(id: String, passphrase: String) {
        prefs.edit().putString("key.$id.passphrase", passphrase).apply()
    }

    fun loadPassphrase(id: String): String? = prefs.getString("key.$id.passphrase", null)

    fun storeHostPassword(hostId: String, password: String) {
        prefs.edit().putString("host.$hostId.password", password).apply()
    }

    fun loadHostPassword(hostId: String): String? = prefs.getString("host.$hostId.password", null)

    fun deleteKey(id: String) {
        prefs.edit()
            .remove("key.$id.pem")
            .remove("key.$id.passphrase")
            .apply()
    }
}
