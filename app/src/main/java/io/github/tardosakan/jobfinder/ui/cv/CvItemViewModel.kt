package io.github.tardosakan.jobfinder.ui.cv

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.tardosakan.jobfinder.ErrorLog
import io.github.tardosakan.jobfinder.data.CvRepository
import io.github.tardosakan.jobfinder.data.problemText
import io.github.tardosakan.jobfinder.model.CvField
import io.github.tardosakan.jobfinder.model.FieldKind
import io.github.tardosakan.jobfinder.model.FieldValue
import io.github.tardosakan.jobfinder.navigation.CvItemKey
import java.io.IOException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import retrofit2.HttpException

/**
 * An item's edit page ([key]): the fields come from the Master CV's last view
 * ([CvRepository.lastMaster]), so the page opens at once. Save sends only what changed:
 * a list item's fields in one call (the server then updates the other language), a new
 * item to Add, contact and summary field by field. A refusal keeps the page open with the
 * server's words.
 */
@HiltViewModel(assistedFactory = CvItemViewModel.Factory::class)
class CvItemViewModel @AssistedInject constructor(
    @Assisted private val key: CvItemKey,
    private val repository: CvRepository?,
    private val errorLog: ErrorLog = ErrorLog { _, _ -> }
) : ViewModel() {
    @AssistedFactory
    interface Factory {
        fun create(key: CvItemKey): CvItemViewModel
    }

    private val state = MutableStateFlow(start())
    val uiState: StateFlow<CvItemUiState> = state.asStateFlow()

    // A new item (+ Add): its fields are the section's blank ones, named without a path.
    private val isNew = key.path.isEmpty() && section()?.blank != null

    private fun section() = repository?.lastMaster?.cvs?.firstOrNull { it.id == key.cvId }
        ?.sections?.firstOrNull { it.name == key.section }

    private fun start(): CvItemUiState {
        val section = section() ?: return CvItemUiState(missing = true)
        val item = if (key.path.isEmpty() && section.blank != null) {
            section.blank
        } else {
            section.items.firstOrNull { it.path == key.path }
        } ?: return CvItemUiState(missing = true)
        return CvItemUiState(
            title = section.title,
            fields = item.fields,
            texts = item.fields.filter { it.kind != FieldKind.CHECK }
                .associate { it.path to textOf(it.value) },
            checks = item.fields.filter { it.kind == FieldKind.CHECK }
                .associate { it.path to ((it.value as? FieldValue.Check)?.on == true) },
            canRemove = key.path.isNotEmpty() && item.removable
        )
    }

    fun setText(path: String, text: String) = state.update {
        it.copy(texts = it.texts + (path to text), error = null)
    }

    fun setCheck(path: String, on: Boolean) = state.update {
        it.copy(checks = it.checks + (path to on), error = null)
    }

    /** Sends what changed; nothing changed: the page just closes. */
    fun save() {
        val now = state.value
        if (now.saving) return
        val changed = now.fields.mapNotNull { field ->
            val value = valueOf(field, now)
            if (isNew || value != field.value) field to value else null
        }
        val repository = repository
        if (changed.isEmpty() || repository == null) {
            state.update { it.copy(done = true) }
            return
        }
        send {
            when {
                isNew -> repository.addItem(
                    key.cvId,
                    key.section,
                    changed.filterNot { (_, v) -> v.isBlank() }
                        .associate { (f, v) -> f.path to v }
                )

                key.path.isEmpty() -> changed.forEach { (f, v) ->
                    repository.editMaster(key.cvId, f.path, v)
                }

                else -> repository.saveItem(
                    key.cvId,
                    key.path,
                    changed.associate { (f, v) -> f.path.substringAfterLast('.') to v }
                )
            }
        }
    }

    /** Removes the item (from both languages of an approved CV). */
    fun remove() {
        val repository = repository ?: return
        send { repository.removeFromMaster(key.cvId, key.path) }
    }

    private fun send(call: suspend () -> Unit) {
        state.update { it.copy(saving = true, error = null) }
        viewModelScope.launch {
            try {
                call()
                state.update { it.copy(saving = false, done = true) }
            } catch (e: HttpException) {
                errorLog.log("Couldn't save a CV item", e)
                state.update { it.copy(saving = false, error = problemText(e) ?: e.message()) }
            } catch (e: IOException) {
                errorLog.log("Couldn't save a CV item", e)
                state.update { it.copy(saving = false, error = "") }
            }
        }
    }
}

/** A saved value as the text box shows it: a list one entry per line. */
private fun textOf(value: FieldValue): String = when (value) {
    is FieldValue.Text -> value.text
    is FieldValue.Lines -> value.lines.joinToString("\n")
    else -> ""
}

/** What the page holds for [field] now, as the value to send (as `FieldEditor` makes it). */
private fun valueOf(field: CvField, state: CvItemUiState): FieldValue {
    val text = state.texts[field.path].orEmpty()
    return when (field.kind) {
        FieldKind.CHECK -> FieldValue.Check(state.checks[field.path] == true)

        FieldKind.LINES -> FieldValue.Lines(linesOf(text))

        FieldKind.CHOICE -> if (text.isEmpty()) FieldValue.Empty else FieldValue.Text(text)

        else -> if (text.isBlank() && field.value == FieldValue.Empty) {
            FieldValue.Empty
        } else {
            FieldValue.Text(text.trim())
        }
    }
}

/** Nothing typed or chosen: a new item leaves the field out (the server keeps it empty). */
private fun FieldValue.isBlank(): Boolean = when (this) {
    is FieldValue.Text -> text.isBlank()
    is FieldValue.Lines -> lines.isEmpty()
    is FieldValue.Check -> !on
    FieldValue.Empty -> true
}
