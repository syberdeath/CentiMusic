package com.centidial.call

import android.Manifest
import android.app.role.RoleManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.telecom.PhoneAccountHandle
import android.telecom.TelecomManager
import com.centidial.data.hasPermission

/** Placing calls and the "default phone app" role. */
object Telephony {

    fun isDefaultDialer(context: Context): Boolean =
        context.getSystemService(TelecomManager::class.java)?.defaultDialerPackage == context.packageName

    /** The system dialog that makes CentiDial the phone app, or null if it already is (or can't be). */
    fun defaultDialerRequest(context: Context): Intent? {
        if (isDefaultDialer(context)) return null
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val roles = context.getSystemService(RoleManager::class.java) ?: return null
            if (roles.isRoleAvailable(RoleManager.ROLE_DIALER) && !roles.isRoleHeld(RoleManager.ROLE_DIALER)) {
                roles.createRequestRoleIntent(RoleManager.ROLE_DIALER)
            } else {
                null
            }
        } else {
            Intent(TelecomManager.ACTION_CHANGE_DEFAULT_DIALER)
                .putExtra(TelecomManager.EXTRA_CHANGE_DEFAULT_DIALER_PACKAGE_NAME, context.packageName)
        }
    }

    fun canCall(context: Context) = context.hasPermission(Manifest.permission.CALL_PHONE)

    /** Places a call through Telecom. Returns false when the permission is missing or Telecom refuses. */
    fun call(context: Context, number: String): Boolean = place(context, Uri.fromParts("tel", number, null))

    fun callVoicemail(context: Context): Boolean = place(context, Uri.fromParts("voicemail", "", null))

    private fun place(context: Context, uri: Uri): Boolean {
        if (!canCall(context)) return false
        val telecom = context.getSystemService(TelecomManager::class.java) ?: return false
        return try {
            telecom.placeCall(uri, Bundle())
            true
        } catch (e: SecurityException) {
            false
        }
    }

    fun message(context: Context, number: String) {
        runCatching {
            context.startActivity(
                Intent(Intent.ACTION_SENDTO, Uri.fromParts("smsto", number, null)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            )
        }
    }

    data class SimAccount(val handle: PhoneAccountHandle, val label: String)

    /** The SIMs / calling accounts the user can pick from. Needs READ_PHONE_STATE. */
    fun callAccounts(context: Context): List<SimAccount> {
        val telecom = context.getSystemService(TelecomManager::class.java) ?: return emptyList()
        return try {
            telecom.callCapablePhoneAccounts.mapIndexed { i, handle ->
                val label = telecom.getPhoneAccount(handle)?.label?.toString()?.takeIf { it.isNotBlank() }
                SimAccount(handle, label ?: "SIM ${i + 1}")
            }
        } catch (e: SecurityException) {
            emptyList()
        }
    }
}
