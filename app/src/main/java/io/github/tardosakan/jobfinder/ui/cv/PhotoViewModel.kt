package io.github.tardosakan.jobfinder.ui.cv

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.tardosakan.jobfinder.ErrorLog
import io.github.tardosakan.jobfinder.data.CvRepository
import io.github.tardosakan.jobfinder.data.problemText
import java.io.IOException
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import retrofit2.HttpException

/**
 * What the Photo screen shows.
 *
 * @property photo the stored photo's bytes; `null`: none.
 * @property problem why the last load or save failed: the server's words, or "" when it
 *   couldn't be reached; `null` when all is well.
 */
data class PhotoUiState(
    val loading: Boolean = true,
    val photo: ByteArray? = null,
    val saving: Boolean = false,
    val problem: String? = null
) {
    // A ByteArray compares by identity; by content here, so equal states are equal.
    override fun equals(other: Any?): Boolean = other is PhotoUiState &&
        loading == other.loading && saving == other.saving && problem == other.problem &&
        photo.contentEquals(other.photo)

    override fun hashCode(): Int = photo.contentHashCode() * 31 + (problem?.hashCode() ?: 0)
}

/** Loads, saves and removes the CV photo. The crop happens on the screen, in memory. */
@HiltViewModel
class PhotoViewModel @Inject constructor(
    private val repository: CvRepository?,
    private val errorLog: ErrorLog = ErrorLog { _, _ -> }
) : ViewModel() {
    private val state = MutableStateFlow(PhotoUiState(loading = repository != null))
    val uiState: StateFlow<PhotoUiState> = state.asStateFlow()

    init {
        refresh()
    }

    /** Loads the stored photo. */
    fun refresh() = run { }

    /** Sends the cropped [jpeg]; the stored photo then loads again. */
    fun save(jpeg: ByteArray) = run { repository -> repository.setPhoto(jpeg) }

    fun remove() = run { repository -> repository.removePhoto() }

    /** Does [change], then loads the photo again; a failure shows its words. */
    private fun run(change: suspend (CvRepository) -> Any?) {
        val repository = repository ?: return
        state.update { it.copy(saving = true, problem = null) }
        viewModelScope.launch {
            try {
                change(repository)
                val photo = repository.photo()
                state.update { it.copy(loading = false, saving = false, photo = photo) }
            } catch (e: HttpException) {
                failed(e, problemText(e) ?: "")
            } catch (e: IOException) {
                failed(e, "")
            }
        }
    }

    private fun failed(e: Exception, words: String) {
        errorLog.log("Photo failed", e)
        state.update { it.copy(loading = false, saving = false, problem = words) }
    }
}
