package io.github.tardosakan.jobfinder.data

import io.github.tardosakan.jobfinder.data.network.CvFieldDto
import io.github.tardosakan.jobfinder.data.network.CvItemDto
import io.github.tardosakan.jobfinder.data.network.CvSectionDto
import io.github.tardosakan.jobfinder.data.network.CvShownDto
import io.github.tardosakan.jobfinder.data.network.CvStateDto
import io.github.tardosakan.jobfinder.data.network.CvViewDto
import io.github.tardosakan.jobfinder.data.network.MarkDto
import io.github.tardosakan.jobfinder.data.network.RequestDto
import io.github.tardosakan.jobfinder.data.network.TailoredOutDto
import io.github.tardosakan.jobfinder.data.network.TailoredViewDto
import kotlinx.serialization.json.JsonPrimitive
import okhttp3.ResponseBody.Companion.toResponseBody
import retrofit2.HttpException
import retrofit2.Response

/** A made-up master CV in [language]: one job, one skill. */
internal fun sampleShown(id: Long, language: String, status: String = "draft") = CvShownDto(
    id,
    language,
    status,
    listOf(
        CvSectionDto(
            "experience",
            "Experience",
            listOf(
                CvItemDto(
                    "experience[0]",
                    listOf(
                        CvFieldDto(
                            "experience[0].title",
                            "Title",
                            "text",
                            JsonPrimitive("Helpdesk $language")
                        )
                    )
                )
            ),
            removable = true
        ),
        CvSectionDto(
            "skills",
            "Skills",
            listOf(
                CvItemDto(
                    "skills[0]",
                    listOf(CvFieldDto("skills[0].name", "Name", "text", JsonPrimitive("Linux")))
                )
            ),
            removable = true,
            blank = CvItemDto("", listOf(CvFieldDto("name", "Name", "text")))
        ),
        CvSectionDto(
            "goal",
            "Summary",
            listOf(
                CvItemDto(
                    "",
                    listOf(CvFieldDto("goal", "Summary", "area", JsonPrimitive("Sysadmin")))
                )
            )
        )
    )
)

/** The view with [cvs] and, when [open], a translation the worker is still doing. */
internal fun sampleView(vararg cvs: CvShownDto, open: Boolean = false) = CvViewDto(
    CvStateDto(
        if (open) {
            listOf(
                RequestDto(4, "cv_translate", "running", true, "Translating…")
            )
        } else {
            emptyList()
        }
    ),
    cvs.toList()
)

/** A refusal as FastAPI sends it: `{"detail": "…"}`. */
internal fun refusal(code: Int, detail: String) = HttpException(
    Response.error<Unit>(code, """{"detail": "$detail"}""".toResponseBody())
)

/** A made-up tailored CV [id]: one job with a 🟡 mark on its tasks. */
internal fun sampleTailored(id: Long = 9, status: String = "draft", canApprove: Boolean = false) =
    TailoredViewDto(
        TailoredOutDto(
            id,
            2,
            status,
            "Junior SOC Analyst",
            "Minta Kft.",
            "https://example.com/ad/2",
            canApprove,
            emptyList()
        ),
        listOf(
            CvSectionDto(
                "experience",
                "Experience",
                listOf(
                    CvItemDto(
                        "experience[0]",
                        listOf(
                            CvFieldDto(
                                "experience[0].bullets",
                                "Tasks",
                                "lines",
                                kotlinx.serialization.json.JsonArray(
                                    listOf(JsonPrimitive("Ran the SIEM"))
                                ),
                                marks = listOf(
                                    MarkDto(
                                        "experience[0].bullets",
                                        "yellow",
                                        "SIEM",
                                        "new: SIEM",
                                        "cv.mark.broader_name",
                                        listOf("New words: SIEM"),
                                        false
                                    )
                                )
                            )
                        ),
                        head = "Helpdesk",
                        removable = true
                    )
                )
            )
        ),
        emptyList()
    )
