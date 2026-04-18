package de.schenkei.mobileterminal.ssh

import de.schenkei.mobileterminal.data.AuthMethod
import de.schenkei.mobileterminal.data.EncryptedKeyStore
import de.schenkei.mobileterminal.data.HostConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import net.schmizz.sshj.DefaultConfig
import net.schmizz.sshj.SSHClient
import net.schmizz.sshj.connection.channel.direct.Session
import net.schmizz.sshj.transport.verification.PromiscuousVerifier
import net.schmizz.sshj.userauth.keyprovider.OpenSSHKeyV1KeyFile
import java.io.InputStream
import java.io.OutputStream

/**
 * Thin-Wrapper um sshj. Exponiert nur Coroutine-freundliche APIs.
 *
 * Lifecycle:
 *  1. [connect] — Handshake, Auth, spawnt ChannelShell mit PTY
 *  2. [output] — Flow<ByteArray> der Shell-Stdout/Stderr
 *  3. [write] — schreibt bytes in Shell-Stdin
 *  4. [resize] — sendet Window-Change-Event (SIGWINCH)
 *  5. [close] — schliesst Channel + Client
 *
 * TODO:
 *  - Known-Hosts-Datei (statt PromiscuousVerifier) in Phase 2
 *  - Agent-Forwarding (Socket-Path-Parameter)
 *  - Connection-Pool fuer Multi-Session gegen selben Host
 */
class SshjClient(
    private val keyStore: EncryptedKeyStore,
) {

    private var client: SSHClient? = null
    private var session: Session? = null
    private var shell: Session.Shell? = null

    suspend fun connect(host: HostConfig, cols: Int, rows: Int) = withContext(Dispatchers.IO) {
        val c = SSHClient(DefaultConfig())
        // MVP: promiscuous — wir ersetzen das mit Known-Hosts in Phase 2.
        c.addHostKeyVerifier(PromiscuousVerifier())
        c.connectTimeout = 10_000
        c.timeout = 0  // keep-alive durch sshj
        c.useCompression()
        c.connect(host.host, host.port)

        when (val auth = host.auth) {
            is AuthMethod.Password -> {
                val pw = keyStore.loadHostPassword(host.id)
                    ?: error("Kein Passwort gespeichert fuer Host ${host.id}")
                c.authPassword(host.user, pw)
            }
            is AuthMethod.PublicKey -> {
                val pem = keyStore.loadPrivateKey(auth.keyId)
                    ?: error("Privater Schluessel ${auth.keyId} nicht im KeyStore")
                val passphrase = keyStore.loadPassphrase(auth.keyId)
                val keyProvider = OpenSSHKeyV1KeyFile().apply {
                    init(pem, null, passphrase?.let { pw -> net.schmizz.sshj.userauth.password.PasswordUtils.createOneOff(pw.toCharArray()) })
                }
                c.authPublickey(host.user, keyProvider)
            }
            is AuthMethod.Agent -> {
                error("Agent-Auth in Android noch nicht implementiert — Phase 2")
            }
        }

        val s = c.startSession()
        s.allocatePTY("xterm-256color", cols, rows, 0, 0, emptyMap())
        val sh = s.startShell()

        host.startup?.command?.let { cmd ->
            sh.outputStream.write((cmd + "\n").toByteArray(Charsets.UTF_8))
            sh.outputStream.flush()
        }

        client = c
        session = s
        shell = sh
    }

    /** Flow ueber Shell-Stdout. Schliessen des Collectors => close(). */
    fun output(): Flow<ByteArray> = callbackFlow {
        val stream: InputStream = shell?.inputStream
            ?: error("Shell noch nicht verbunden — erst connect() aufrufen")

        val buffer = ByteArray(4096)
        while (!isClosedForSend) {
            val n = try {
                stream.read(buffer)
            } catch (t: Throwable) {
                close(t); break
            }
            if (n <= 0) { close(); break }
            trySend(buffer.copyOf(n))
        }
        awaitClose { runCatching { close() } }
    }.flowOn(Dispatchers.IO)

    suspend fun write(bytes: ByteArray) = withContext(Dispatchers.IO) {
        val out: OutputStream = shell?.outputStream ?: return@withContext
        out.write(bytes)
        out.flush()
    }

    suspend fun resize(cols: Int, rows: Int) = withContext(Dispatchers.IO) {
        shell?.changeWindowDimensions(cols, rows, 0, 0)
    }

    fun close() {
        runCatching { shell?.close() }
        runCatching { session?.close() }
        runCatching { client?.disconnect() }
        shell = null
        session = null
        client = null
    }

    val isConnected: Boolean
        get() = client?.isConnected == true && shell != null
}
