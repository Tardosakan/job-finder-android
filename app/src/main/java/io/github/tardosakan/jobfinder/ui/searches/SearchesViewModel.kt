package io.github.tardosakan.jobfinder.ui.searches

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.tardosakan.jobfinder.ErrorLog
import io.github.tardosakan.jobfinder.data.FeedRepository
import io.github.tardosakan.jobfinder.data.network.SearchDto
import io.github.tardosakan.jobfinder.data.network.SearchesDto
import io.github.tardosakan.jobfinder.data.problemText
import java.io.IOException
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.SerializationException
import retrofit2.HttpException

/**
 * My searches.
 *
 * @property searches the account's keywords, as the server keeps them.
 * @property maxPages the most pages a search may have (the 1 | 2 switch).
 * @property pages the pages chosen for the next add.
 * @property keyword what is typed in the box.
 * @property saving an add or remove is on its way (Add is off meanwhile).
 * @property problem the server's own words for a refusal (in the account's language).
 * @property failed the last change didn't reach the server.
 * @property added a search was added: its first jobs come after the next morning run.
 * @property unreachable the list couldn't be loaded.
 */
data class SearchesUiState(
    val loading: Boolean = true,
    val searches: List<SearchDto> = emptyList(),
    val maxPages: Int = 2,
    val pages: Int = 2,
    val keyword: String = "",
    val saving: Boolean = false,
    val problem: String? = null,
    val failed: Boolean = false,
    val added: Boolean = false,
    val unreachable: Boolean = false
)

/** The account's own profession.hu keywords: list, add, remove (the server checks each). */
@HiltViewModel
class SearchesViewModel @Inject constructor(
    private val repository: FeedRepository?,
    private val errorLog: ErrorLog = ErrorLog { _, _ -> }
) : ViewModel() {
    private val state =
        MutableStateFlow(
            SearchesUiState(
                loading = repository != null,
                unreachable =
                    repository == null
            )
        )
    val uiState: StateFlow<SearchesUiState> = state.asStateFlow()

    init {
        load()
    }

    private fun load() {
        if (repository == null) return
        viewModelScope.launch {
            try {
                show(repository.searches())
            } catch (e: IOException) {
                errorLog.log("Couldn't load the searches", e)
                state.update { it.copy(loading = false, unreachable = true) }
            } catch (e: HttpException) {
                errorLog.log("Couldn't load the searches", e)
                state.update { it.copy(loading = false, unreachable = true) }
            } catch (e: SerializationException) {
                errorLog.log("Couldn't load the searches", e)
                state.update { it.copy(loading = false, unreachable = true) }
            }
        }
    }

    fun setKeyword(text: String) = state.update { it.copy(keyword = text) }

    fun setPages(pages: Int) = state.update { it.copy(pages = pages) }

    /** Adds the typed keyword; nothing while another change is on its way or the box is blank. */
    fun add() {
        val now = state.value
        if (repository == null || now.saving || now.keyword.isBlank()) return
        change { repository.addSearch(now.keyword, now.pages) }
    }

    /** Removes search [id]. */
    fun remove(id: Long) {
        if (repository == null || state.value.saving) return
        change(adding = false) { repository.removeSearch(id) }
    }

    private fun change(adding: Boolean = true, call: suspend () -> SearchesDto) {
        state.update { it.copy(saving = true, problem = null, failed = false) }
        viewModelScope.launch {
            try {
                show(call())
                state.update { if (adding) it.copy(keyword = "", added = true) else it }
            } catch (e: HttpException) {
                errorLog.log("The server refused a search change", e)
                val words = problemText(e)
                state.update { it.copy(saving = false, problem = words, failed = words == null) }
            } catch (e: IOException) {
                errorLog.log("Couldn't save a search change", e)
                state.update { it.copy(saving = false, failed = true) }
            } catch (e: SerializationException) {
                errorLog.log("Couldn't read the searches", e)
                state.update { it.copy(saving = false, failed = true) }
            }
        }
    }

    private fun show(answer: SearchesDto) = state.update {
        it.copy(
            loading = false,
            saving = false,
            searches = answer.searches,
            maxPages = answer.maxPages,
            pages = it.pages.coerceIn(1, answer.maxPages)
        )
    }
}
