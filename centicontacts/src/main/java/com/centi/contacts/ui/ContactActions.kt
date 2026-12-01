package com.centi.contacts.ui

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.ContactsContract
import android.provider.Settings
import android.widget.Toast
import com.centi.contacts.data.Contact

/** Hand-offs to the system: the dialer, messages, mail, maps and the system contact editor. */
object ContactActions {
    fun call(context: Context, number: String) =
        launch(context, Intent(Intent.ACTION_DIAL, Uri.fromParts("tel", number, null)), "No phone app found")

    fun message(context: Context, number: String) =
        launch(context, Intent(Intent.ACTION_SENDTO, Uri.fromParts("smsto", number, null)), "No messaging app found")

    fun email(context: Context, address: String) =
        launch(context, Intent(Intent.ACTION_SENDTO, Uri.fromParts("mailto", address, null)), "No mail app found")

    fun map(context: Context, address: String) =
        launch(context, Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=" + Uri.encode(address))), "No maps app found")

    fun add(context: Context) =
        launch(
            context,
            Intent(Intent.ACTION_INSERT).setType(ContactsContract.Contacts.CONTENT_TYPE),
            "No contacts editor found",
        )

    /** New contact with the number from the keypad already filled in. */
    fun addNumber(context: Context, number: String) =
        launch(
            context,
            Intent(Intent.ACTION_INSERT, ContactsContract.Contacts.CONTENT_URI)
                .putExtra(ContactsContract.Intents.Insert.PHONE, number),
            "No contacts editor found",
        )

    fun edit(context: Context, contact: Contact) {
        val uri = ContactsContract.Contacts.getLookupUri(contact.id, contact.lookupKey)
        launch(
            context,
            Intent(Intent.ACTION_EDIT).setDataAndType(uri, ContactsContract.Contacts.CONTENT_ITEM_TYPE)
                .putExtra("finishActivityOnSaveCompleted", true),
            "No contacts editor found",
        )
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
        launch(context, Intent(Intent.ACTION_VIEW, ContactsContract.Contacts.CONTENT_URI), "No contacts app found")

    fun appSettings(context: Context) =
        launch(
            context,
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null)),
            "Couldn't open settings",
        )

    private fun launch(context: Context, intent: Intent, failure: String) {
        try {
            context.startActivity(intent)
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(context, failure, Toast.LENGTH_SHORT).show()
        } catch (_: SecurityException) {
            Toast.makeText(context, failure, Toast.LENGTH_SHORT).show()
        }
    }
}
