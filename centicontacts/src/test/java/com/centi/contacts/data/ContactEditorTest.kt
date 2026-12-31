package com.centi.contacts.data

import android.content.ContentProvider
import android.content.ContentUris
import android.content.ContentValues
import android.content.Intent
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.net.Uri
import android.provider.ContactsContract
import com.centi.contacts.ui.Page
import com.centi.contacts.ui.filledFrom
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/** Stands in for Android's contacts storage: every raw contact is a contact of its own, unless a test joins two. */
class FakeContacts : ContentProvider() {
    lateinit var db: SQLiteDatabase

    override fun onCreate(): Boolean {
        db = SQLiteDatabase.create(null)
        db.execSQL("CREATE TABLE raw_contacts (_id INTEGER PRIMARY KEY, contact_id INTEGER, account_name TEXT, account_type TEXT, deleted INTEGER DEFAULT 0)")
        db.execSQL("CREATE TABLE data (_id INTEGER PRIMARY KEY, raw_contact_id INTEGER, mimetype TEXT, is_super_primary INTEGER DEFAULT 0, data1 TEXT, data2 TEXT, data3 TEXT, data4 TEXT, data5 TEXT)")
        db.execSQL("CREATE VIEW contacts AS SELECT DISTINCT contact_id AS _id, 'k' || contact_id AS lookup, NULL AS photo_uri FROM raw_contacts WHERE deleted = 0")
        db.execSQL("CREATE VIEW data_view AS SELECT data.*, contact_id FROM data JOIN raw_contacts ON raw_contact_id = raw_contacts._id")
        return true
    }

    private fun where(uri: Uri, selection: String?) =
        uri.pathSegments.getOrNull(1)?.toLongOrNull()?.let { "_id = $it" } ?: selection

    override fun query(uri: Uri, projection: Array<out String>?, selection: String?, args: Array<out String>?, sort: String?): Cursor {
        val table = uri.pathSegments[0].let { if (it == "data") "data_view" else it }
        return db.query(table, projection, where(uri, selection), args, null, null, sort)
    }

    override fun insert(uri: Uri, values: ContentValues?): Uri {
        val table = uri.pathSegments[0]
        val id = db.insertOrThrow(table, "_id", ContentValues(values))
        if (table == "raw_contacts") db.execSQL("UPDATE raw_contacts SET contact_id = _id WHERE _id = $id")
        return ContentUris.withAppendedId(uri, id)
    }

    override fun update(uri: Uri, values: ContentValues?, selection: String?, args: Array<out String>?) =
        db.update(uri.pathSegments[0], values, where(uri, selection), args)

    override fun delete(uri: Uri, selection: String?, args: Array<out String>?): Int =
        if (uri.pathSegments[0] == "contacts") db.delete("raw_contacts", "contact_id = ${uri.lastPathSegment}", null)
        else db.delete(uri.pathSegments[0], where(uri, selection), args)

    override fun getType(uri: Uri): String? = null
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ContactEditorTest {
    private val context = RuntimeEnvironment.getApplication()
    private lateinit var phone: FakeContacts
    private lateinit var editor: ContactEditor
    private val google = ContactAccount("someone@example.com", "com.google")

    @Before fun setUp() {
        phone = Robolectric.setupContentProvider(FakeContacts::class.java, ContactsContract.AUTHORITY)
        editor = ContactEditor(context)
    }

    private fun raw(contact: Long, account: ContactAccount): Long {
        phone.db.execSQL("INSERT INTO raw_contacts (contact_id, account_name, account_type) VALUES (?, ?, ?)", arrayOf<Any?>(contact, account.name, account.type))
        return one("SELECT max(_id) FROM raw_contacts")!!.toLong()
    }

    private fun row(raw: Long, mime: String, vararg data: String?) = phone.db.execSQL(
        "INSERT INTO data (raw_contact_id, mimetype, data1, data2, data3, data4, data5) VALUES (?, ?, ?, ?, ?, ?, ?)",
        arrayOf<Any?>(raw, mime, *Array(5) { data.getOrNull(it) }),
    )

    private fun one(sql: String): String? = phone.db.rawQuery(sql, null).use { if (it.moveToFirst()) it.getString(0) else null }

    private val nameMime = ContactsContract.CommonDataKinds.StructuredName.CONTENT_ITEM_TYPE
    private val phoneMime = ContactsContract.CommonDataKinds.Phone.CONTENT_ITEM_TYPE

    @Test fun savesANewContactAndReadsItBack() = runBlocking {
        val draft = ContactDraft().filledFrom(Page.Edit(number = "+971 56 000 0000", name = "Maria dela Cruz")).let {
            it.copy(emails = listOf(DraftField(5, "maria@example.com", 1)), note = "Met at work", company = "Centi")
        }
        val id = editor.save(ContactSource(), draft, google)
        val back = editor.load(id)!!
        assertEquals("Maria dela" to "Cruz", back.draft.first to back.draft.last)
        assertEquals(listOf("+971 56 000 0000"), back.draft.phones.map { it.value })
        assertEquals(listOf("maria@example.com"), back.draft.emails.map { it.value })
        assertEquals("Met at work", back.draft.note)
        assertEquals("Centi", back.draft.company)
        assertEquals("com.google", one("SELECT account_type FROM raw_contacts"))
    }

    @Test fun addsANumberAndKeepsTheRest() = runBlocking {
        val r = raw(1, google)
        row(r, nameMime, "Dr Ana Reyes", "Ana", "Reyes", "Dr")
        row(r, phoneMime, "+63 917 000 0000", "2")
        row(r, "vnd.android.cursor.item/website", "example.com")
        val source = editor.load(1)!!
        editor.save(source, source.draft.filledFrom(Page.Edit(1, number = "+971 50 000 0000")), google)
        assertEquals(listOf("+63 917 000 0000", "+971 50 000 0000"), editor.load(1)!!.draft.phones.map { it.value })
        assertEquals("the title in front of the name", "Dr", one("SELECT data4 FROM data WHERE mimetype = '$nameMime'"))
        assertEquals("example.com", one("SELECT data1 FROM data WHERE mimetype LIKE '%website'"))
        assertEquals("1", one("SELECT count(*) FROM raw_contacts"))
    }

    @Test fun birthdayIsAddedChangedAndRemoved() = runBlocking {
        val id = editor.save(ContactSource(), ContactDraft(first = "Ana", birthday = "--05-12"), google)
        assertEquals("--05-12", editor.load(id)!!.draft.birthday)
        assertEquals("3", one("SELECT data2 FROM data WHERE mimetype LIKE '%contact_event'"))
        editor.load(id)!!.let { editor.save(it, it.draft.copy(birthday = "1990-05-13"), google) }
        assertEquals("1990-05-13", editor.load(id)!!.draft.birthday)
        editor.load(id)!!.let { editor.save(it, it.draft.copy(birthday = ""), google) }
        assertEquals("0", one("SELECT count(*) FROM data WHERE mimetype LIKE '%contact_event'"))
    }

    @Test fun mergingJoinsEveryPairAndUndoLetsGo() = runBlocking {
        phone.db.execSQL("CREATE TABLE aggregation_exceptions (_id INTEGER, type INTEGER, raw_contact_id1 INTEGER, raw_contact_id2 INTEGER)")
        phone.db.execSQL("INSERT INTO aggregation_exceptions (type) VALUES (9)")
        val raws = listOf(raw(1, google), raw(2, google), raw(3, ContactAccount.PHONE))
        raw(4, google)
        val merger = ContactMerger(context)
        val joined = merger.merge(listOf(1, 2, 3))
        assertEquals(raws, joined)
        assertEquals("1", one("SELECT type FROM aggregation_exceptions"))
        assertNull("one entry alone", merger.merge(listOf(4)))
        assertTrue(merger.split(joined!!))
        assertEquals("0", one("SELECT type FROM aggregation_exceptions"))
    }

    @Test fun changesTypesAndRemovesNumbers() = runBlocking {
        val r = raw(1, google)
        row(r, nameMime, "Ana Reyes", "Ana", "Reyes")
        row(r, phoneMime, "111111", "2")
        row(r, phoneMime, "222222", "0", "Boat")
        val source = editor.load(1)!!
        assertEquals("Boat", source.draft.phones[1].label)
        val kept = source.draft.phones[1].copy(type = 3, label = null)
        editor.save(source, source.draft.copy(first = "Anna", phones = listOf(kept)), google)
        val back = editor.load(1)!!.draft
        assertEquals("Anna", back.first)
        assertEquals(listOf(Triple("222222", 3, null as String?)), back.phones.map { Triple(it.value, it.type, it.label) })
    }

    @Test fun theSameNumberInTwoAccountsIsOneLineAndMessagingAppsAreLeftAlone() = runBlocking {
        val first = raw(1, google)
        val second = raw(1, ContactAccount.PHONE)
        val chat = raw(1, ContactAccount("WhatsApp", "com.whatsapp"))
        row(first, nameMime, "Ana Reyes", "Ana", "Reyes")
        listOf(first, second, chat).forEach { row(it, phoneMime, "111111", "2") }
        val source = editor.load(1)!!
        assertEquals(1, source.draft.phones.size)
        editor.save(source, source.draft.copy(phones = listOf(source.draft.phones[0].copy(value = "333333"))), google)
        assertEquals("2", one("SELECT count(*) FROM data WHERE data1 = '333333'"))
        assertEquals("111111", one("SELECT data1 FROM data WHERE raw_contact_id = $chat"))
    }

    @Test fun nothingChangedWritesNothing() = runBlocking {
        val r = raw(1, google)
        row(r, nameMime, "Juan Dela Cruz", "Juan", "Cruz", null, "Dela")
        val source = editor.load(1)!!
        assertEquals("Juan Dela", source.draft.first)
        assertEquals(1L, editor.save(source, source.draft, google))
        assertEquals("Dela", one("SELECT data5 FROM data"))
    }

    @Test fun deletes() = runBlocking {
        raw(1, google)
        assertTrue(editor.delete(1))
        assertNull(editor.load(1))
    }

    @Test fun offersOnlyPlacesThatCanBeWritten() = runBlocking {
        raw(1, ContactAccount("WhatsApp", "com.whatsapp")); raw(2, google); raw(3, ContactAccount("SIM", "vnd.sec.contact.sim"))
        assertEquals(listOf("someone@example.com", "This phone"), editor.accounts().map { it.label })
        assertTrue(ContactAccount("x", "com.simplemobiletools.contacts").isWritable)
    }

    @Test fun aNumberAlreadyThereIsNotAddedTwice() {
        val has = ContactDraft(first = "Ana", phones = listOf(DraftField(1, "+971500000000", 2)))
        assertEquals(1, has.filledFrom(Page.Edit(1, number = "+971 50 000 0000")).phones.size)
        assertFalse(ContactDraft().filledFrom(Page.Edit()).hasContent)
    }

    /** CentiMessage and other apps ask Android for "a contact editor": CentiContact must be offered. */
    @Test fun answersInsertAndEdit() {
        listOf(
            Intent(Intent.ACTION_INSERT).setType(ContactsContract.Contacts.CONTENT_TYPE),
            Intent(Intent.ACTION_INSERT).setType(ContactsContract.RawContacts.CONTENT_TYPE),
            Intent(Intent.ACTION_EDIT).setType(ContactsContract.Contacts.CONTENT_ITEM_TYPE),
        ).forEach { intent ->
            assertTrue("$intent", context.packageManager.queryIntentActivities(intent, 0).any { it.activityInfo.packageName == context.packageName })
        }
    }
}
