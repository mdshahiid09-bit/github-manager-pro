package com.githubmanager.shahid.app.feature.repos.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.githubmanager.shahid.app.core.network.ApiResult
import com.githubmanager.shahid.app.core.storage.CachedRepoEntity
import com.githubmanager.shahid.app.feature.repos.data.RepoRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class RepoFilter { ALL, PUBLIC, PRIVATE, ARCHIVED, FAVORITES }
enum class RepoSort(val apiValue: String) { UPDATED("updated"), NAME("full_name"), CREATED("created") }

data class ReposUiState(
    val searchQuery: String = "",
    val filter: RepoFilter = RepoFilter.ALL,
    val sort: RepoSort = RepoSort.UPDATED,
    val isLoading: Boolean = false,
    val isLoadingMore: Boolean = false,
    val hasNextPage: Boolean = false,
    val currentPage: Int = 1,
    val errorMessage: String? = null,
    val statusMessage: String? = null
)

class ReposViewModel(
    private val repoRepository: RepoRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(ReposUiState())
    val uiState: StateFlow<ReposUiState> = _uiState.asStateFlow()

    val filteredRepos: StateFlow<List<CachedRepoEntity>> = combine(
        repoRepository.observeCachedRepos(),
        _uiState
    ) { repos, state ->
        repos.filter { repo ->
            val matchesQuery = state.searchQuery.isBlank() ||
                repo.name.contains(state.searchQuery, ignoreCase = true) ||
                repo.description.contains(state.searchQuery, ignoreCase = true)
            val matchesFilter = when (state.filter) {
                RepoFilter.ALL -> true
                RepoFilter.PUBLIC -> !repo.isPrivate
                RepoFilter.PRIVATE -> repo.isPrivate
                RepoFilter.ARCHIVED -> repo.isArchived
                RepoFilter.FAVORITES -> repo.isFavorite
            }
            matchesQuery && matchesFilter
        }.let { list ->
            when (state.sort) {
                RepoSort.UPDATED -> list.sortedWith(compareByDescending<CachedRepoEntity> { it.isFavorite }.thenByDescending { it.updatedAt })
                RepoSort.NAME -> list.sortedWith(compareByDescending<CachedRepoEntity> { it.isFavorite }.thenBy { it.name.lowercase() })
                RepoSort.CREATED -> list.sortedWith(compareByDescending<CachedRepoEntity> { it.isFavorite }.thenByDescending { it.id })
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        refresh()
    }

    fun onSearchChanged(q: String) {
        _uiState.value = _uiState.value.copy(searchQuery = q)
    }

    fun onFilterChanged(filter: RepoFilter) {
        _uiState.value = _uiState.value.copy(filter = filter)
    }

    fun onSortChanged(sort: RepoSort) {
        _uiState.value = _uiState.value.copy(sort = sort)
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null, currentPage = 1)
            when (val res = repoRepository.fetchRepos(sort = _uiState.value.sort.apiValue, page = 1)) {
                is ApiResult.Success -> _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    hasNextPage = res.pagination.hasNext,
                    currentPage = 1
                )
                is ApiResult.Error -> _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    errorMessage = res.message
                )
            }
        }
    }

    fun loadNextPage() {
        val state = _uiState.value
        if (state.isLoadingMore || !state.hasNextPage) return
        viewModelScope.launch {
            val next = state.currentPage + 1
            _uiState.value = state.copy(isLoadingMore = true)
            when (val res = repoRepository.fetchRepos(sort = state.sort.apiValue, page = next)) {
                is ApiResult.Success -> _uiState.value = _uiState.value.copy(
                    isLoadingMore = false,
                    hasNextPage = res.pagination.hasNext,
                    currentPage = next
                )
                is ApiResult.Error -> _uiState.value = _uiState.value.copy(
                    isLoadingMore = false,
                    errorMessage = res.message
                )
            }
        }
    }

    fun toggleFavorite(repo: CachedRepoEntity) {
        viewModelScope.launch {
            repoRepository.toggleFavorite(repo.id, !repo.isFavorite)
        }
    }

    fun forkRepo(owner: String, name: String) {
        viewModelScope.launch {
            when (val res = repoRepository.forkRepo(owner, name)) {
                is ApiResult.Success -> {
                    _uiState.value = _uiState.value.copy(statusMessage = "Forked $owner/$name")
                    refresh()
                }
                is ApiResult.Error -> _uiState.value = _uiState.value.copy(errorMessage = res.message)
            }
        }
    }

    fun deleteRepo(owner: String, name: String, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            when (val res = repoRepository.deleteRepo(owner, name)) {
                is ApiResult.Success -> {
                    _uiState.value = _uiState.value.copy(statusMessage = "Deleted $owner/$name")
                    onDone()
                }
                is ApiResult.Error -> _uiState.value = _uiState.value.copy(errorMessage = res.message)
            }
        }
    }

    fun createRepo(
        name: String,
        description: String,
        isPrivate: Boolean,
        autoInit: Boolean,
        gitignore: String?,
        license: String?,
        starterTemplate: String?,
        onCreated: (String, String) -> Unit
    ) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null)
            when (val res = repoRepository.createRepo(name, description, isPrivate, autoInit, gitignore, license, starterTemplate)) {
                is ApiResult.Success -> {
                    _uiState.value = _uiState.value.copy(isLoading = false, statusMessage = "Created ${res.data.fullName}")
                    refresh()
                    onCreated(res.data.owner.login, res.data.name)
                }
                is ApiResult.Error -> _uiState.value = _uiState.value.copy(isLoading = false, errorMessage = res.message)
            }
        }
    }

    fun clearStatus() {
        _uiState.value = _uiState.value.copy(statusMessage = null, errorMessage = null)
    }
}
