package com.schmitzplex.golangkanban.ui.board

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.schmitzplex.golangkanban.data.model.Card
import com.schmitzplex.golangkanban.data.model.Category
import com.schmitzplex.golangkanban.data.model.Status
import com.schmitzplex.golangkanban.data.repository.KanbanRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

private val HELPDESK_CATEGORY = Category(
    id = -1, name = "Helpdesk", slug = "__helpdesk__", rowOrder = 999, locked = true
)

@HiltViewModel
class BoardViewModel @Inject constructor(
    private val repository: KanbanRepository
) : ViewModel() {

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _categories = MutableStateFlow<List<Category>>(emptyList())
    val categories: StateFlow<List<Category>> = _categories.asStateFlow()

    private val _statuses = MutableStateFlow<List<Status>>(emptyList())
    val statuses: StateFlow<List<Status>> = _statuses.asStateFlow()

    private val _cards = MutableStateFlow<List<Card>>(emptyList())
    val cards: StateFlow<List<Card>> = _cards.asStateFlow()

    private val _selectedCategory = MutableStateFlow<Category?>(null)
    val selectedCategory: StateFlow<Category?> = _selectedCategory.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    // Non-fatal errors shown as Snackbar (don't replace the board)
    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    private val _needsRelogin = MutableStateFlow(false)
    val needsRelogin: StateFlow<Boolean> = _needsRelogin.asStateFlow()

    init {
        loadAllData()
    }

    fun selectCategory(category: Category) {
        _selectedCategory.value = category
    }

    fun clearError() {
        _errorMessage.value = null
    }

    fun clearSnackbar() {
        _snackbarMessage.value = null
    }

    fun loadAllData() {
        viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = null

            val categoriesResult = repository.getCategories()
            val statusesResult = repository.getStatuses()
            val cardsResult = repository.getCards()

            when {
                categoriesResult.isFailure -> {
                    val msg = categoriesResult.exceptionOrNull()?.message ?: ""
                    if (msg.contains("401")) { repository.clearSession(); _needsRelogin.value = true }
                    else _errorMessage.value = "Failed to load categories: $msg"
                }
                statusesResult.isFailure -> {
                    val msg = statusesResult.exceptionOrNull()?.message ?: ""
                    if (msg.contains("401")) { repository.clearSession(); _needsRelogin.value = true }
                    else _errorMessage.value = "Failed to load statuses: $msg"
                }
                cardsResult.isFailure -> {
                    val msg = cardsResult.exceptionOrNull()?.message ?: ""
                    if (msg.contains("401")) { repository.clearSession(); _needsRelogin.value = true }
                    else _errorMessage.value = "Failed to load cards: $msg"
                }
                else -> {
                    _categories.value = (categoriesResult.getOrNull() ?: emptyList()) + HELPDESK_CATEGORY
                    _statuses.value = statusesResult.getOrNull() ?: emptyList()
                    _cards.value = cardsResult.getOrNull() ?: emptyList()
                }
            }

            _isLoading.value = false
        }
    }

    fun createCard(title: String, description: String, subtasks: String) {
        val selectedCategory = _selectedCategory.value ?: return
        viewModelScope.launch {
            repository.createCard(
                title = title,
                description = description,
                subtasks = subtasks,
                status = "todo",
                category = selectedCategory.slug
            ).onSuccess {
                loadAllData()
            }.onFailure {
                _snackbarMessage.value = "Failed to create card: ${it.message}"
            }
        }
    }

    fun updateCard(id: Int, title: String, description: String, subtasks: String) {
        viewModelScope.launch {
            repository.updateCard(id, title, description, subtasks)
                .onSuccess { loadAllData() }
                .onFailure { _snackbarMessage.value = "Failed to update card: ${it.message}" }
        }
    }

    fun deleteCard(id: Int) {
        viewModelScope.launch {
            repository.deleteCard(id)
                .onSuccess { loadAllData() }
                .onFailure { _snackbarMessage.value = "Failed to delete card: ${it.message}" }
        }
    }

    fun clearStatus(statusSlug: String) {
        val categorySlug = _selectedCategory.value?.slug ?: return
        val toDelete = _cards.value.filter {
            it.status == statusSlug && it.category == categorySlug
        }
        if (toDelete.isEmpty()) return
        viewModelScope.launch {
            var failures = 0
            for (card in toDelete) {
                repository.deleteCard(card.id).onFailure { failures++ }
            }
            if (failures > 0) {
                _snackbarMessage.value = "Cleared with $failures failure(s)"
            }
            loadAllData()
        }
    }

    fun moveCard(id: Int, status: String, category: String) {
        viewModelScope.launch {
            repository.moveCard(id, status, category)
                .onSuccess { loadAllData() }
                .onFailure { _snackbarMessage.value = "Failed to move card: ${it.message}" }
        }
    }

    fun toggleSubtask(id: Int, index: Int) {
        viewModelScope.launch {
            repository.toggleSubtask(id, index)
                .onSuccess { loadAllData() }
                .onFailure { _snackbarMessage.value = "Failed to toggle subtask: ${it.message}" }
        }
    }
}
