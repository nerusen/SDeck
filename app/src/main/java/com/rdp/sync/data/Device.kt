package com.rdp.sync.data

import androidx.room.ColumnInfo
import androidx.room.Ignore
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "devices")
class Device(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val host: String,
    val port: Int = 3389,
    val username: String,
    val password: String,
    val domain: String = "",
    @ColumnInfo(defaultValue = "''") val rdpServerName: String = "",
    val width: Int = 1280,
    val height: Int = 720,
    @ColumnInfo(defaultValue = "0") val passwordFormat: Int = 0,
    @ColumnInfo(defaultValue = "0") val sortOrder: Int = 0,
    @ColumnInfo(defaultValue = "1") val clipboardSync: Boolean = true,
    @ColumnInfo(defaultValue = "1") val remoteAudio: Boolean = true,
    @ColumnInfo(defaultValue = "0") val adminMode: Boolean = false,
    @ColumnInfo(defaultValue = "'GLOBAL'") val orientationOverride: String = "GLOBAL",
    @ColumnInfo(defaultValue = "'LOCAL'") val soundMode: String = "LOCAL",
    @ColumnInfo(defaultValue = "0") val redirectMicrophone: Boolean = false,
    @ColumnInfo(defaultValue = "0") val redirectCamera: Boolean = false,
    @ColumnInfo(defaultValue = "0") val redirectLocation: Boolean = false,
    @ColumnInfo(defaultValue = "0") val redirectStorage: Boolean = false,
    @ColumnInfo(defaultValue = "0") val swapMouseButtons: Boolean = false,
    @ColumnInfo(defaultValue = "100") val desktopScaleFactor: Int = 100,
    @ColumnInfo(defaultValue = "''") val gatewayId: String = "",
    @ColumnInfo(defaultValue = "1") val bypassGatewayForLocal: Boolean = true,
    @ColumnInfo(defaultValue = "''") val credentialId: String = "",
    @ColumnInfo(defaultValue = "'PROFILE'") val resolutionMode: String = "PROFILE",
    @ColumnInfo(defaultValue = "'DIRECT_TOUCH'") val inputMode: String = "DIRECT_TOUCH",
    @ColumnInfo(defaultValue = "'DESKTOP'") val launchMode: String = "DESKTOP",
    @ColumnInfo(defaultValue = "''") val remoteAppProgram: String = "",
    @ColumnInfo(defaultValue = "''") val remoteAppArgs: String = "",
    @ColumnInfo(defaultValue = "''") val remoteAppWorkDir: String = ""
) {
    /** Only in-memory state. Ciphertext never leaves the repository. */
    @Ignore var credentialUnavailable: Boolean = false
    @Ignore var passwordProvided: Boolean = true

    /** Unlike a generated data-class copy, security presentation flags must survive copies. */
    fun copy(
        id: Long = this.id,
        name: String = this.name,
        host: String = this.host,
        port: Int = this.port,
        username: String = this.username,
        password: String = this.password,
        domain: String = this.domain,
        rdpServerName: String = this.rdpServerName,
        width: Int = this.width,
        height: Int = this.height,
        passwordFormat: Int = this.passwordFormat,
        sortOrder: Int = this.sortOrder,
        clipboardSync: Boolean = this.clipboardSync,
        remoteAudio: Boolean = this.remoteAudio,
        adminMode: Boolean = this.adminMode,
        orientationOverride: String = this.orientationOverride,
        soundMode: String = this.soundMode,
        redirectMicrophone: Boolean = this.redirectMicrophone,
        redirectCamera: Boolean = this.redirectCamera,
        redirectLocation: Boolean = this.redirectLocation,
        redirectStorage: Boolean = this.redirectStorage,
        swapMouseButtons: Boolean = this.swapMouseButtons,
        desktopScaleFactor: Int = this.desktopScaleFactor,
        gatewayId: String = this.gatewayId,
        bypassGatewayForLocal: Boolean = this.bypassGatewayForLocal,
        credentialId: String = this.credentialId,
        resolutionMode: String = this.resolutionMode,
        inputMode: String = this.inputMode,
        launchMode: String = this.launchMode,
        remoteAppProgram: String = this.remoteAppProgram,
        remoteAppArgs: String = this.remoteAppArgs,
        remoteAppWorkDir: String = this.remoteAppWorkDir,
        credentialUnavailable: Boolean = this.credentialUnavailable,
        passwordProvided: Boolean = this.passwordProvided
    ): Device =
        Device(
            id, name, host, port, username, password, domain, rdpServerName,
            width, height, passwordFormat, sortOrder, clipboardSync, remoteAudio, adminMode,
            orientationOverride, soundMode, redirectMicrophone, redirectCamera, redirectLocation,
            redirectStorage, swapMouseButtons, desktopScaleFactor, gatewayId, bypassGatewayForLocal,
            credentialId, resolutionMode, inputMode, launchMode, remoteAppProgram,
            remoteAppArgs, remoteAppWorkDir
        ).also {
            it.credentialUnavailable = credentialUnavailable
            it.passwordProvided = passwordProvided
        }

    override fun toString(): String = "Device(id=$id, credentials=REDACTED)"

    // Include transient availability in StateFlow equality (an empty valid password is NOT a locked one).
    override fun equals(other: Any?): Boolean = other is Device && id == other.id && name == other.name &&
        host == other.host && port == other.port && username == other.username && password == other.password &&
        domain == other.domain && rdpServerName == other.rdpServerName && width == other.width &&
        height == other.height && passwordFormat == other.passwordFormat && sortOrder == other.sortOrder &&
        clipboardSync == other.clipboardSync && remoteAudio == other.remoteAudio && adminMode == other.adminMode &&
        orientationOverride == other.orientationOverride && soundMode == other.soundMode &&
        redirectMicrophone == other.redirectMicrophone && redirectCamera == other.redirectCamera &&
        redirectLocation == other.redirectLocation && redirectStorage == other.redirectStorage &&
        swapMouseButtons == other.swapMouseButtons && desktopScaleFactor == other.desktopScaleFactor &&
        gatewayId == other.gatewayId && bypassGatewayForLocal == other.bypassGatewayForLocal &&
        credentialId == other.credentialId && resolutionMode == other.resolutionMode && inputMode == other.inputMode &&
        credentialUnavailable == other.credentialUnavailable && passwordProvided == other.passwordProvided &&
        launchMode == other.launchMode && remoteAppProgram == other.remoteAppProgram &&
        remoteAppArgs == other.remoteAppArgs && remoteAppWorkDir == other.remoteAppWorkDir

    override fun hashCode(): Int = arrayOf(
        id, name, host, port, username, password, domain, rdpServerName,
        width, height, passwordFormat, sortOrder, clipboardSync, remoteAudio, adminMode,
        orientationOverride, soundMode, redirectMicrophone, redirectCamera, redirectLocation,
        redirectStorage, swapMouseButtons, desktopScaleFactor, gatewayId, bypassGatewayForLocal,
        credentialId, resolutionMode, inputMode, launchMode, remoteAppProgram,
        remoteAppArgs, remoteAppWorkDir, credentialUnavailable, passwordProvided
    ).contentHashCode()
}
