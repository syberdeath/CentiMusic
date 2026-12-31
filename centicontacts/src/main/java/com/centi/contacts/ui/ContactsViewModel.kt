package com.centi.contacts.ui

import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import com.centi.contacts.widget.FavouritesWidget
import android.app.Application
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.centi.contacts.BirthdayReminders
import com.centi.contacts.data.BirthdayPerson
import com.centi.contacts.data.ContactMerger
import com.centi.contacts.data.DuplicateGroup
import com.centi.contacts.data.Duplicates
import com.centi.contacts.data.ContactAccount
import com.centi.contacts.data.ContactDraft
import com.centi.contacts.data.ContactEditor
import com.centi.contacts.data.ContactSource
import com.centi.contacts.data.DraftField
import com.centi.contacts.data.splitName
import android.provider.ContactsContract.CommonDataKinds.Email
import android.provider.ContactsContract.CommonDataKinds.Phone
import android.provider.ContactsContract.CommonDataKinds.StructuredPostal
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.centi.contacts.data.Contact
import com.centi.contacts.data.ContactDetail
import com.centi.contacts.data.ContactGroup
import com.centi.contacts.data.ContactsRepository
import com.centi.contacts.data.Settings
import com.centi.contacts.data.SettingsStore
import com.centi.contacts.data.sortedForList
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ContactsUiState(
    val loading: Boolean = true,
    val granted: Boolean = false,
    val contacts: List<Contact> = emptyList(),
    val error: String? = null,
    val groups: List<ContactGroup> = emptyList(),
) {
    val favourites: List<Contact> get() = contacts.filter { it.starred }
}

sealed interface DetailState {
    data object Loading : DetailState
    data object Missing : DetailState
    data class Loaded(val detail: ContactDetail) : DetailState
}

/** The contact in the editor, as it was and as it is now. */
data class EditingState(
    val page: Page.Edit,
    val loading: Boolean = true,
    val missing: Boolean = false,
    val saving: Boolean = false,
    val source: ContactSource = ContactSource(),
    /** What the editor opened with: anything different is a change to ask about. */
    val opened: ContactDraft = ContactDraft(),
    val draft: ContactDraft = ContactDraft(),
    val accounts: List<ContactAccount> = listOf(ContactAccount.PHONE),
    val account: ContactAccount = ContactAccount.PHONE,
) {
    val changed: Boolean get() = !loading && !missing && draft != opened
}

class ContactsViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = ContactsRepository(app)
    private val granted = MutableStateFlow<Boolean?>(null)
    private val store = SettingsStore.get(app)
    val settings: StateFlow<Settings> = store.settings

    fun updateSettings(change: (Settings) -> Settings) = store.update(change)

    @OptIn(ExperimentalCoroutinesApi::class)
    val state: StateFlow<ContactsUiState> = granted
        .flatMapLatest { g ->
            when (g) {
                null -> flowOf(ContactsUiState(loading = true))
                false -> flowOf(ContactsUiState(loading = false, granted = false))
                true -> combine(repo.contacts(), repo.groups(), store.settings) { list, groups, s ->
                    ContactsUiState(loading = false, granted = true, contacts = list.sortedForList(s.sortByLastName), groups = groups)
                }
                    .catch { emit(ContactsUiState(loading = false, granted = true, error = it.message ?: "Unknown error")) }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ContactsUiState())

    init {
        // The home screen widget follows changes to the favourites made here.
        viewModelScope.launch {
            state.filter { !it.loading }.map { it.granted to it.favourites }.distinctUntilChanged()
                .collect { FavouritesWidget().refresh(app) }
        }
    }

    fun setPermission(isGranted: Boolean) {
        granted.value = isGranted
    }

    // ---- Duplicates ----

    private val merger = ContactMerger(app)

    /** Contacts that look like one person; null while they are being compared. */
    val duplicates: StateFlow<List<DuplicateGroup>?> = combine(repo.contacts(), store.settings) { list, s -> Duplicates.find(merger.cards(list), s.notDuplicates) }
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun merge(groups: List<DuplicateGroup>, onDone: (List<List<Long>>) -> Unit) {
        viewModelScope.launch { onDone(groups.mapNotNull { g -> merger.merge(g.people.map { it.contact.id }) }) }
    }

    fun undoMerge(joined: List<List<Long>>) {
        viewModelScope.launch { joined.forEach { merger.split(it) } }
    }

    fun notDuplicates(group: DuplicateGroup) = updateSettings { it.copy(notDuplicates = it.notDuplicates + group.key) }

    // ---- Birthdays ----

    /** Null while they are being read. */
    val birthdays: StateFlow<List<BirthdayPerson>?> = repo.birthdays().map<List<BirthdayPerson>, List<BirthdayPerson>?> { it }
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun updateReminders(change: (Settings) -> Settings) {
        updateSettings(change)
        BirthdayReminders.schedule(getApplication(), store.settings.value)
    }

    /** Pages over the tabs. */
    val stack = mutableStateListOf<Page>()

    /** Opened by another app for one contact: Back returns to that app. */
    var finishOnEmpty = false

    private val editor = ContactEditor(app)

    var editing by mutableStateOf<EditingState?>(null)
        private set

    fun startEditing(page: Page.Edit) {
        if (editing?.page === page) return
        editing = EditingState(page)
        viewModelScope.launch {
            val source = if (page.id == null) ContactSource() else runCatching { editor.load(page.id) }.getOrNull()
            val accounts = editor.accounts()
            if (editing?.page !== page) return@launch
            if (source == null) {
                editing = EditingState(page, loading = false, missing = true)
                return@launch
            }
            val draft = source.draft.filledFrom(page)
            val account = accounts.firstOrNull { it.name == store.lastAccount?.first && it.type == store.lastAccount?.second } ?: accounts.first()
            editing = EditingState(page, loading = false, source = source, opened = draft, draft = draft, accounts = accounts, account = account)
        }
    }

    fun changeDraft(draft: ContactDraft) {
        editing = editing?.copy(draft = draft)
    }

    fun chooseAccount(account: ContactAccount) {
        editing = editing?.copy(account = account)
    }

    /** Stores the contact; [onDone] gets its id, or null when Android refused. */
    fun saveEditing(onDone: (Long?) -> Unit) {
        val now = editing ?: return
        if (now.saving) return
        editing = now.copy(saving = true)
        viewModelScope.launch {
            val id = runCatching { editor.save(now.source, now.draft, now.account) }.onFailure { Log.w("ContactEditor", "Couldn't save", it) }.getOrNull()
            if (id != null && now.source.rawId == null) store.lastAccount = now.account.name to now.account.type
            editing = editing?.copy(saving = false)
            onDone(id)
        }
    }

    fun deleteEditing(onDone: (Boolean) -> Unit) {
        val id = editing?.source?.contactId ?: return
        viewModelScope.launch { onDone(runCatching { editor.delete(id) }.getOrDefault(false)) }
    }

    fun detail(id: Long): Flow<DetailState> =
        repo.detail(id)
            .map { if (it == null) DetailState.Missing else DetailState.Loaded(it) }
            .catch { emit(DetailState.Missing) }

    suspend fun contactIdFor(uri: android.net.Uri): Long? = repo.contactIdFor(uri)
    suspend fun contactIdForNumber(number: String): Long? = repo.contactIdForNumber(number)
    suspend fun contactIdForEmail(email: String): Long? = repo.contactIdForEmail(email)

    fun setStarred(id: Long, starred: Boolean, onResult: (Boolean) -> Unit = {}) {
        viewModelScope.launch { onResult(repo.setStarred(id, starred)) }
    }
}

/** Adds what another app handed over, leaving what the contact already has. */
internal fun ContactDraft.filledFrom(page: Page.Edit): ContactDraft {
    fun List<DraftField>.plusNew(value: String?, type: Int): List<DraftField> {
        if (value.isNullOrBlank() || any { it.value.filterNot(Char::isWhitespace).equals(value.filterNot(Char::isWhitespace), ignoreCase = true) }) return this
        return this + DraftField(NEW_KEYS, value.trim(), type)
    }
    val (f, l) = splitName(page.name.orEmpty())
    val named = first.isNotBlank() || last.isNotBlank()
    return copy(
        first = if (named) first else f, last = if (named) last else l,
        company = company.ifBlank { page.company.orEmpty() }, title = title.ifBlank { page.title.orEmpty() }, note = note.ifBlank { page.note.orEmpty() },
        phones = phones.plusNew(page.number, Phone.TYPE_MOBILE), emails = emails.plusNew(page.email, Email.TYPE_HOME),
        addresses = addresses.plusNew(page.address, StructuredPostal.TYPE_HOME),
    // A new contact starts with an empty phone line, ready to type in.
    ).let { d -> if (page.id == null && d.phones.isEmpty()) d.copy(phones = listOf(DraftField(NEW_KEYS, "", Phone.TYPE_MOBILE))) else d }
}
