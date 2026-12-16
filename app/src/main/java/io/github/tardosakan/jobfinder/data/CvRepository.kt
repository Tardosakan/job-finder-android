package io.github.tardosakan.jobfinder.data

import io.github.tardosakan.jobfinder.data.network.AddInDto
import io.github.tardosakan.jobfinder.data.network.CvApi
import io.github.tardosakan.jobfinder.data.network.CvFieldDto
import io.github.tardosakan.jobfinder.data.network.CvSectionDto
import io.github.tardosakan.jobfinder.data.network.FieldInDto
import io.github.tardosakan.jobfinder.data.network.ImportInDto
import io.github.tardosakan.jobfinder.data.network.ItemInDto
import io.github.tardosakan.jobfinder.data.network.MarkDto
import io.github.tardosakan.jobfinder.data.network.PathInDto
import io.github.tardosakan.jobfinder.data.network.PhotoInDto
import io.github.tardosakan.jobfinder.data.network.apiJson
import io.github.tardosakan.jobfinder.model.CvField
import io.github.tardosakan.jobfinder.model.CvItem
import io.github.tardosakan.jobfinder.model.CvRequest
import io.github.tardosakan.jobfinder.model.CvSection
import io.github.tardosakan.jobfinder.model.FieldKind
import io.github.tardosakan.jobfinder.model.FieldValue
import io.github.tardosakan.jobfinder.model.Mark
import io.github.tardosakan.jobfinder.model.MasterCv
import io.github.tardosakan.jobfinder.model.MasterCvState
import io.github.tardosakan.jobfinder.model.TailoredCv
import io.github.tardosakan.jobfinder.model.Zone
import java.util.Base64
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.jsonPrimitive
import retrofit2.HttpException

/**
 * The CV screens' one door to the server, as [FeedRepository] is the Feed's. Errors reach
 * the caller; [problemText] turns a refusal into the server's own words.
 */
class CvRepository(private val api: CvApi) {
    /** [master]'s last answer, in memory only: Master CV opened again shows it at once. */
    @Volatile
    var lastMaster: MasterCvState? = null
        private set

    private val changed = MutableStateFlow(0)

    /** Counts the master CV changes made through here: the Master CV loads again on each. */
    val changes: StateFlow<Int> = changed.asStateFlow()

    /** Both master CVs, their sections and the worker's requests. */
    suspend fun master(): MasterCvState {
        val view = api.cvView()
        return MasterCvState(
            cvs = view.cvs.map { cv ->
                MasterCv(cv.id, cv.language, cv.status, cv.sections.map { it.toSection() })
            },
            requests = view.state.requests.map {
                CvRequest(it.id, it.kind, it.status, it.open, it.message, it.retry)
            },
            notes = view.state.notes
        ).also { lastMaster = it }
    }

    /** Sends a CV PDF to be read; the bytes go as base64 and are not kept. */
    suspend fun importCv(filename: String, pdf: ByteArray) {
        api.importCv(ImportInDto(filename, Base64.getEncoder().encodeToString(pdf)))
    }

    /** Saves the fields of item [item] (`experience[1]`), by field name. */
    suspend fun saveItem(id: Long, item: String, values: Map<String, FieldValue>) {
        api.cvItem(id, ItemInDto(item, values.mapValues { it.value.toItemJson() }))
        changed.update { it + 1 }
    }

    /** Adds a new item to [section] (`skills`); a field left out is empty. */
    suspend fun addItem(id: Long, section: String, values: Map<String, FieldValue>) {
        api.cvAdd(id, AddInDto(section, values.mapValues { it.value.toItemJson() }))
        changed.update { it + 1 }
    }

    /** Sends the last failed update of the other language again. */
    suspend fun retryMirror() {
        api.cvMirrorRetry()
    }

    suspend fun editMaster(id: Long, path: String, value: FieldValue) {
        api.cvField(id, FieldInDto(path, value.toJson()))
        changed.update { it + 1 }
    }

    suspend fun removeFromMaster(id: Long, path: String) {
        api.cvRemove(id, PathInDto(path))
        changed.update { it + 1 }
    }

    suspend fun approveMaster(id: Long) = api.cvApprove(id)

    /** Tailored CV [id] with its sections and marks. */
    suspend fun tailored(id: Long): TailoredCv {
        val view = api.tailoredView(id)
        val out = view.out
        return TailoredCv(
            id = out.id,
            decisionId = out.decisionId,
            status = out.status,
            title = out.title,
            company = out.company,
            url = out.url,
            canApprove = out.canApprove,
            problems = out.problemTexts,
            sections = view.sections.map { it.toSection() },
            other = view.other.map { it.toMark() }
        )
    }

    suspend fun editTailored(id: Long, path: String, value: FieldValue) {
        api.tailoredField(id, FieldInDto(path, value.toJson()))
    }

    suspend fun removeFromTailored(id: Long, path: String) {
        api.tailoredRemove(id, PathInDto(path))
    }

    suspend fun confirm(id: Long, path: String) {
        api.tailoredConfirm(id, PathInDto(path))
    }

    suspend fun approveTailored(id: Long) {
        api.tailoredApprove(id)
    }

    /** The CV photo's bytes; `null` when there is none (the server's 404). */
    suspend fun photo(): ByteArray? = try {
        api.photo().bytes()
    } catch (e: HttpException) {
        if (e.code() == 404) null else throw e
    }

    /** Sends a new CV photo (a JPEG); the server keeps only the latest. */
    suspend fun setPhoto(jpeg: ByteArray) {
        api.setPhoto(PhotoInDto(Base64.getEncoder().encodeToString(jpeg)))
    }

    suspend fun removePhoto() {
        api.removePhoto()
    }

    /** Approved tailored CV [id]'s PDF bytes. */
    suspend fun pdf(id: Long): ByteArray = api.pdf(id).bytes()
}

/** The server's words for a refusal (FastAPI's `{"detail": "…"}`); `null` without them. */
fun problemText(e: HttpException): String? {
    val body = e.response()?.errorBody()?.string() ?: return null
    return runCatching {
        (apiJson.parseToJsonElement(body) as? JsonObject)?.get("detail")?.jsonPrimitive?.content
    }.getOrNull()
}

/** As `ItemIn` takes it: text, a list, a boolean, or null for nothing set. */
private fun FieldValue.toItemJson(): JsonElement = when (this) {
    is FieldValue.Text -> JsonPrimitive(text)
    is FieldValue.Lines -> JsonArray(lines.map { JsonPrimitive(it) })
    is FieldValue.Check -> JsonPrimitive(on)
    FieldValue.Empty -> JsonNull
}

/** As the web page sends it: text and choices as a string, lines as a list, a switch as "true"/"false". */
private fun FieldValue.toJson(): JsonElement = when (this) {
    is FieldValue.Text -> JsonPrimitive(text)
    is FieldValue.Lines -> JsonArray(lines.map { JsonPrimitive(it) })
    is FieldValue.Check -> JsonPrimitive(on.toString())
    FieldValue.Empty -> JsonPrimitive("")
}

private fun CvSectionDto.toSection(): CvSection = CvSection(
    name = name,
    title = title,
    removable = removable,
    flag = flag,
    blank = blank?.let { CvItem("", "", "", false, it.fields.map { f -> f.toField() }) },
    items = items.map { item ->
        CvItem(
            path = item.path,
            head = item.head.ifEmpty { item.title },
            sub = item.sub.ifEmpty { item.subtitle },
            // A master section's items can go when the section's can; a tailored item says.
            removable = item.removable || (removable && item.path.isNotEmpty()),
            fields = item.fields.map { it.toField() },
            marks = item.marks.map { it.toMark() }
        )
    }
)

private fun CvFieldDto.toField(): CvField = CvField(
    path = path,
    label = label,
    kind = when (kind) {
        "area" -> FieldKind.AREA
        "lines" -> FieldKind.LINES
        "check" -> FieldKind.CHECK
        "choice" -> FieldKind.CHOICE
        else -> FieldKind.TEXT
    },
    value = value.toFieldValue(),
    choices = choices,
    flag = flag,
    marks = marks.map { it.toMark() },
    choiceLabels = choiceLabels
)

/** A JSON value as a [FieldValue]: a list, a boolean, a string, or [FieldValue.Empty]. */
private fun JsonElement.toFieldValue(): FieldValue = when (this) {
    is JsonArray -> FieldValue.Lines(map { it.jsonPrimitive.content })

    JsonNull -> FieldValue.Empty

    is JsonPrimitive -> booleanOrNull?.takeIf { !isString }?.let { FieldValue.Check(it) }
        ?: FieldValue.Text(content)

    else -> FieldValue.Empty
}

/** A zone the app doesn't know (a newer server) blocks, rather than slip by. */
private fun MarkDto.toMark(): Mark = Mark(
    path = path,
    zone = if (zone == "yellow") Zone.YELLOW else Zone.RED,
    text = text,
    detail = detail,
    notes = notes,
    confirmed = confirmed
)
