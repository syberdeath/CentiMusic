package com.centi.contacts.ui

import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import com.centi.contacts.widget.FavouritesWidget
import android.app.Application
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
