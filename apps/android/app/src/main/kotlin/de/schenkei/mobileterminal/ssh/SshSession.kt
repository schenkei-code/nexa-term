package de.schenkei.mobileterminal.ssh

import de.schenkei.mobileterminal.data.HostConfig
import kotlinx.coroutines.flow.Flow

/**
 * Plattform-unabhaengige Session-Abstraktion. Erlaubt spaeter, Mosh oder
 * lokale PTY als Alternative unterzuschieben, ohne dass Session-Manager
 * umgebaut werden muss.
 */
interface SshSession {
    val isConnected: Boolean
    suspend fun connect(host: HostConfig, cols: Int, rows: Int)
    fun output(): Flow<ByteArray>
    suspend fun write(bytes: ByteArray)
    suspend fun resize(cols: Int, rows: Int)
    fun close()
}

class SshjSession(
    private val client: SshjClient,
) : SshSession {
    override val isConnected: Boolean get() = client.isConnected

    override suspend fun connect(host: HostConfig, cols: Int, rows: Int) =
        client.connect(host, cols, rows)

    override fun output(): Flow<ByteArray> = client.output()
    override suspend fun write(bytes: ByteArray) = client.write(bytes)
    override suspend fun resize(cols: Int, rows: Int) = client.resize(cols, rows)
    override fun close() = client.close()
}
