package com.centidial.contacts

import android.content.ActivityNotFoundException
import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import android.net.Uri
import android.os.Build
import android.provider.ContactsContract
import com.centidial.data.DialSettings

/**
 * Hands contact management to the separate Contacts app. CentiDial only reads contacts (caller ID,
 * names in Recents, keypad search); viewing, adding and editing contacts happen in that app.
 *
 * The app is found at runtime, never hard-coded: the one picked in Settings if it's still installed,
 * otherwise the best match among apps that declare themselves a contacts app, preferring one the
 * user installed over the phone's built-in one.
 */
object ExternalContacts {

    /**
     * Centi Contacts, the companion Contacts app. Preferred whenever it's installed. It opens on its
     * main screen only: it doesn't accept "open this contact" or "add this number" intents.
     */
    const val CENTI_CONTACTS = "com.centi.contacts"

    data class ContactsApp(val packageName: String, val label: String, val isSystem: Boolean)

    /** What happened when we tried to open the Contacts app, for the caller to message. */
    enum class Result { Opened, NotInstalled }

    /** Intents a contacts app answers. Mirrored by the <queries> block in the manifest. */
    private fun discoveryIntents(): List<Intent> = listOf(
        Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_CONTACTS),
        Intent(Intent.ACTION_VIEW, ContactsContract.Contacts.CONTENT_URI),
        Intent(Intent.ACTION_INSERT).setType(ContactsContract.Contacts.CONTENT_TYPE),
        Intent(Intent.ACTION_INSERT_OR_EDIT).setType(ContactsContract.Contacts.CONTENT_ITEM_TYPE),
    )

    @Suppress("DEPRECATION")
    private fun PackageManager.query(intent: Intent): List<ResolveInfo> =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0L))
        } else {
            queryIntentActivities(intent, 0)
        }

    /** Every installed app that can act as the Contacts app, user-installed ones first. */
    fun candidates(context: Context): List<ContactsApp> {
        val pm = context.packageManager
        val seen = LinkedHashMap<String, ContactsApp>()
        discoveryIntents().forEach { intent ->
            runCatching { pm.query(intent) }.getOrDefault(emptyList()).forEach { info ->
                val app = info.activityInfo?.applicationInfo ?: return@forEach
                val pkg = app.packageName
                if (pkg == context.packageName || pkg in seen) return@forEach
                val system = app.flags and (ApplicationInfo.FLAG_SYSTEM or ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) != 0
                seen[pkg] = ContactsApp(pkg, app.loadLabel(pm).toString(), system)
            }
        }
        if (CENTI_CONTACTS !in seen && launchIntent(context, CENTI_CONTACTS) != null) {
            seen[CENTI_CONTACTS] = ContactsApp(CENTI_CONTACTS, labelOf(context, CENTI_CONTACTS) ?: "Centi Contacts", false)
        }
        return seen.values.sortedWith(
            compareBy<ContactsApp> { it.packageName != CENTI_CONTACTS }.thenBy { it.isSystem }.thenBy { it.label.lowercase() },
        )
    }

    /** Other launchable apps, for a Contacts app that doesn't declare contacts intents. */
    fun otherApps(context: Context): List<ContactsApp> {
        val pm = context.packageManager
        val known = candidates(context).map { it.packageName }.toSet()
        val launcher = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        return runCatching { pm.query(launcher) }.getOrDefault(emptyList())
            .mapNotNull { it.activityInfo?.applicationInfo }
            .filter { it.packageName != context.packageName && it.packageName !in known }
            .distinctBy { it.packageName }
            .map { app ->
                val system = app.flags and (ApplicationInfo.FLAG_SYSTEM or ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) != 0
                ContactsApp(app.packageName, app.loadLabel(pm).toString(), system)
            }
            .sortedBy { it.label.lowercase() }
    }

    /** The Contacts app to use: the saved choice if still installed, else the best candidate. */
    fun resolve(context: Context): ContactsApp? {
        val saved = DialSettings.current(context).contactsPackage
        val all = candidates(context)
        if (saved != null) {
            all.firstOrNull { it.packageName == saved }?.let { return it }
            // Chosen app may not declare contacts intents; accept it while it's installed.
            launchIntent(context, saved)?.let { return ContactsApp(saved, labelOf(context, saved) ?: saved, false) }
        }
        // Centi Contacts declares no contacts intents, so look for it by package.
        launchIntent(context, CENTI_CONTACTS)?.let {
            return ContactsApp(CENTI_CONTACTS, labelOf(context, CENTI_CONTACTS) ?: "Centi Contacts", false)
        }
        return all.firstOrNull()
    }

    @Suppress("DEPRECATION")
    private fun labelOf(context: Context, pkg: String): String? = runCatching {
        val pm = context.packageManager
        pm.getApplicationInfo(pkg, 0).loadLabel(pm).toString()
    }.getOrNull()

    private fun launchIntent(context: Context, pkg: String): Intent? = runCatching {
        context.packageManager.getLaunchIntentForPackage(pkg)
    }.getOrNull()

    private fun start(context: Context, intent: Intent): Boolean = try {
        context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        true
    } catch (e: ActivityNotFoundException) {
        false
    } catch (e: SecurityException) {
        false
    }

    /** Tries [specific] inside the Contacts app, then just opens the app. */
    private fun openWith(context: Context, specific: Intent?): Result {
        val app = resolve(context) ?: return Result.NotInstalled
        if (specific != null && start(context, Intent(specific).setPackage(app.packageName))) return Result.Opened
        val main = launchIntent(context, app.packageName)
            ?: Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_CONTACTS).setPackage(app.packageName)
        return if (start(context, main)) Result.Opened else Result.NotInstalled
    }

    /** The Contacts button: opens the Contacts app's main screen. */
    fun openApp(context: Context): Result = openWith(context, null)

    /** Opens one contact in the Contacts app. */
    fun openContact(context: Context, contactId: Long, lookupKey: String? = null): Result {
        val uri = if (lookupKey != null) {
            ContactsContract.Contacts.getLookupUri(contactId, lookupKey)
        } else {
            ContentUris.withAppendedId(ContactsContract.Contacts.CONTENT_URI, contactId)
        }
        return openWith(context, Intent(Intent.ACTION_VIEW, uri))
    }

    /** Shows the contact with this number, or offers to create one, in the Contacts app. */
    fun openNumber(context: Context, number: String): Result {
        val app = resolve(context) ?: return Result.NotInstalled
        val show = Intent(ContactsContract.Intents.SHOW_OR_CREATE_CONTACT, Uri.fromParts("tel", number, null))
            .putExtra(ContactsContract.Intents.EXTRA_FORCE_CREATE, false)
            .setPackage(app.packageName)
        if (start(context, show)) return Result.Opened
        return addNumber(context, number)
    }

    /**
     * Adds this number to a new or existing contact: in the Contacts app if it accepts that, otherwise
     * in the phone's own contact editor (Centi Contacts can't receive a number to save).
     */
    fun addNumber(context: Context, number: String): Result {
        val insert = Intent(Intent.ACTION_INSERT_OR_EDIT)
            .setType(ContactsContract.Contacts.CONTENT_ITEM_TYPE)
            .putExtra(ContactsContract.Intents.Insert.PHONE, number)
        val app = resolve(context)
        if (app != null && start(context, Intent(insert).setPackage(app.packageName))) return Result.Opened
        if (start(context, insert)) return Result.Opened
        return openWith(context, null)
    }

    const val NOT_INSTALLED_MESSAGE = "No Contacts app found. Install your Contacts app or pick one in Settings."
}
