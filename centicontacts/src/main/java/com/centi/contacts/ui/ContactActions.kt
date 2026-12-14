package com.centi.contacts.ui

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.ContactsContract
import android.provider.Settings
import android.widget.Toast
import androidx.core.content.ContextCompat
import com.centi.contacts.data.Contact

/**
 * Hand-offs to other apps. Calls and the dialer go to CentiDial when it's installed (the sister
 * app), otherwise to whatever phone app the phone uses. Creating and editing a contact use the
 * phone's own contact editor; CentiContacts never declares those actions itself, so there's no loop.
 */
object ContactActions {
    /** CentiDial, the companion phone app. */
    const val CENTI_DIAL = "com.centidial"

    fun isInstalled(context: Context, pkg: String): Boolean =
        runCatching { context.packageManager.getLaunchIntentForPackage(pkg) != null }.getOrDefault(false)

    fun canCallDirectly(context: Context): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.CALL_PHONE) == PackageManager.PERMISSION_GRANTED

    /** Places the call through the default phone app (CentiDial when it's the default). */
    fun callNow(context: Context, number: String) {
        if (!canCallDirectly(context)) return dial(context, number)
        val call = Intent(Intent.ACTION_CALL, Uri.fromParts("tel", number, null))
        if (!start(context, call)) dial(context, number)
    }

    /** Puts the number on the dialer's keypad: CentiDial's if installed. */
    fun dial(context: Context, number: String) {
        val intent = Intent(Intent.ACTION_DIAL, Uri.fromParts("tel", number, null))
        if (isInstalled(context, CENTI_DIAL) && start(context, Intent(intent).setPackage(CENTI_DIAL))) return
        launch(context, intent, "No phone app found")
    }

    /** The Dialer button: opens CentiDial, or the phone's dialer. */
    fun openDialer(context: Context) {
        context.packageManager.getLaunchIntentForPackage(CENTI_DIAL)?.let { if (start(context, it)) return }
        launch(context, Intent(Intent.ACTION_DIAL), "No phone app found")
    }

    fun message(context: Context, number: String) =
        launch(context, Intent(Intent.ACTION_SENDTO, Uri.fromParts("smsto", number, null)), "No messaging app found")

    fun email(context: Context, address: String) =
        launch(context, Intent(Intent.ACTION_SENDTO, Uri.fromParts("mailto", address, null)), "No mail app found")

    fun map(context: Context, address: String) =
        launch(context, Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=" + Uri.encode(address))), "No maps app found")

    /** New contact in the phone's editor, optionally pre-filled. */
    fun add(context: Context, number: String? = null, email: String? = null, name: String? = null) {
        val intent = Intent(Intent.ACTION_INSERT, ContactsContract.Contacts.CONTENT_URI).apply {
            number?.let { putExtra(ContactsContract.Intents.Insert.PHONE, it) }
            email?.let { putExtra(ContactsContract.Intents.Insert.EMAIL, it) }
            name?.let { putExtra(ContactsContract.Intents.Insert.NAME, it) }
        }
        launch(context, editorFor(context, intent), "No contacts editor found")
    }

    /** Opens the phone's editor for [contact], optionally adding a number or email to it. */
    fun edit(context: Context, contact: Contact, number: String? = null, email: String? = null) {
        val uri = ContactsContract.Contacts.getLookupUri(contact.id, contact.lookupKey)
        val intent = Intent(Intent.ACTION_EDIT).setDataAndType(uri, ContactsContract.Contacts.CONTENT_ITEM_TYPE)
            .putExtra("finishActivityOnSaveCompleted", true)
            .apply {
                number?.let { putExtra(ContactsContract.Intents.Insert.PHONE, it) }
                email?.let { putExtra(ContactsContract.Intents.Insert.EMAIL, it) }
            }
        launch(context, editorFor(context, intent), "No contacts editor found")
    }

    fun share(context: Context, contact: Contact) {
        val uri = Uri.withAppendedPath(ContactsContract.Contacts.CONTENT_VCARD_URI, contact.lookupKey)
        val send = Intent(Intent.ACTION_SEND)
            .setType(ContactsContract.Contacts.CONTENT_VCARD_TYPE)
            .putExtra(Intent.EXTRA_STREAM, uri)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        launch(context, Intent.createChooser(send, "Share ${contact.name}"), "Nothing to share with")
    }

    /** The phone's own Contacts app: accounts, import / export, merging. */
    fun openSystemContacts(context: Context) =
        launch(context, editorFor(context, Intent(Intent.ACTION_VIEW, ContactsContract.Contacts.CONTENT_URI)), "No contacts app found")

    fun appSettings(context: Context) =
        launch(
            context,
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null)),
            "Couldn't open settings",
        )

    /** Pins [intent] to another app that handles it, never to CentiContacts itself. */
    @Suppress("DEPRECATION")
    private fun editorFor(context: Context, intent: Intent): Intent {
        val other = runCatching { context.packageManager.queryIntentActivities(intent, 0) }.getOrDefault(emptyList())
            .mapNotNull { it.activityInfo?.packageName }
            .firstOrNull { it != context.packageName }
        return if (other != null) Intent(intent).setPackage(other) else intent
    }

    private fun start(context: Context, intent: Intent): Boolean = try {
        context.startActivity(intent)
        true
    } catch (_: ActivityNotFoundException) {
        false
    } catch (_: SecurityException) {
        false
    }

    private fun launch(context: Context, intent: Intent, failure: String) {
        if (!start(context, intent)) Toast.makeText(context, failure, Toast.LENGTH_SHORT).show()
    }
}
