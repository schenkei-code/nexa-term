package de.schenkei.mobileterminal.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Kotlin-Spiegel von `packages/shared/src/host-config.ts`.
 * Source of truth bleibt TypeScript — hier manuell gepflegt, bis
 * kotlinx-serialization-Codegen steht.
 */
@Serializable
data class HostConfig(
    val id: String,
    val label: String,
    val host: String,
    val port: Int = 22,
    val user: String,
    val auth: AuthMethod,
    val mosh: MoshConfig = MoshConfig(),
    val startup: StartupConfig? = null,
    val theme: String? = null,
    val tags: List<String> = emptyList(),
    val tailscaleNodeId: String? = null,
    val createdAt: String,
    val updatedAt: String,
)

@Serializable
sealed class AuthMethod {
    @Serializable
    @SerialName("password")
    data object Password : AuthMethod()

    @Serializable
    @SerialName("public_key")
    data class PublicKey(val keyId: String) : AuthMethod()

    @Serializable
    @SerialName("agent")
    data class Agent(val agentSocket: String? = null) : AuthMethod()
}

@Serializable
data class MoshConfig(
    val enabled: Boolean = false,
    val server: String? = null,
    val ports: List<Int>? = null,   // [from, to]
)

@Serializable
data class StartupConfig(
    val command: String? = null,
    val claudeProject: String? = null,
)
