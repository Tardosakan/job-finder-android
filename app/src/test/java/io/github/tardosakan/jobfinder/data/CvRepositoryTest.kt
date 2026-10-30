package io.github.tardosakan.jobfinder.data

import io.github.tardosakan.jobfinder.data.network.CvViewDto
import io.github.tardosakan.jobfinder.data.network.TailoredViewDto
import io.github.tardosakan.jobfinder.data.network.apiJson
import io.github.tardosakan.jobfinder.model.FieldKind
import io.github.tardosakan.jobfinder.model.FieldValue
import io.github.tardosakan.jobfinder.model.Zone
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** The CV routes' JSON (as the server writes it, made-up CVs) as the app's own models. */
class CvRepositoryTest {
    private val masterJson = """
        {"state": {"requests": [{"id": 4, "kind": "cv_translate", "status": "running",
            "open": true, "message": "Translating…"}], "cvs": []},
         "cvs": [{"id": 3, "language": "hu", "status": "draft", "sections": [
            {"name": "contact", "title": "Contact", "removable": false, "flag": null,
             "items": [{"path": "", "fields": [
                {"path": "contact.name", "label": "Name", "kind": "text",
                 "value": "Teszt Elek", "choices": [], "flag": null}]}]},
            {"name": "skills", "title": "Skills", "removable": true, "flag": null,
             "items": [{"path": "skills[0]", "fields": [
                {"path": "skills[0].name", "label": "Name", "kind": "text",
                 "value": "Linux", "choices": [], "flag": null},
                {"path": "skills[0].level", "label": "Level", "kind": "choice",
                 "value": null, "choices": ["", "basic", "good"], "flag": "Check this"},
                {"path": "skills[0].tools", "label": "Tools", "kind": "lines",
                 "value": ["bash", "vim"], "choices": [], "flag": null},
                {"path": "skills[0].current", "label": "Now", "kind": "check",
                 "value": true, "choices": [], "flag": null}]}]}]}]}
    """.trimIndent()

    private fun tailoredJson(zone: String = "yellow") = """
        {"out": {"id": 9, "decision_id": 2, "status": "draft", "language": "en",
            "section_set": "default", "cv": {}, "marks": [], "problems": [],
            "problem_texts": ["Too long"], "confirmed": [], "can_approve": false,
            "pages": 1, "max_pages": 2, "title": "Junior SOC Analyst",
            "company": "Minta Kft.", "url": "https://example.com/ad/2"},
         "sections": [{"name": "experience", "title": "Experience", "items": [
            {"path": "experience[0]", "head": "Helpdesk", "sub": "Példa Zrt. · 2022–",
             "removable": true, "marks": [], "fields": [
                {"path": "experience[0].bullets", "label": "Tasks", "kind": "lines",
                 "value": ["Ran the SIEM"], "marks": [
                    {"path": "experience[0].bullets", "zone": "$zone", "text": "SIEM",
                     "detail": "new: SIEM", "kind": "cv.mark.broader_name",
                     "notes": ["New words: SIEM"], "confirmed": false}]}]}]}],
         "other": []}
    """.trimIndent()

    private fun repository(api: FakeCvApi) = CvRepository(api)

    @Test
    fun masterViewMapsFieldKinds() = runTest {
        val api = FakeCvApi(view = apiJson.decodeFromString<CvViewDto>(masterJson))

        val state = repository(api).master()

        assertEquals(listOf("Translating…"), state.requests.map { it.message })
        assertTrue(state.requests.single().open)
        val cv = state.cvs.single()
        assertEquals(Triple(3L, "hu", "draft"), Triple(cv.id, cv.language, cv.status))
        val fields = cv.sections[1].items.single().fields
        assertEquals(
            listOf(FieldKind.TEXT, FieldKind.CHOICE, FieldKind.LINES, FieldKind.CHECK),
            fields.map { it.kind }
        )
        assertEquals(FieldValue.Text("Linux"), fields[0].value)
        assertEquals(FieldValue.Empty, fields[1].value)
        assertEquals("Check this", fields[1].flag)
        assertEquals(FieldValue.Lines(listOf("bash", "vim")), fields[2].value)
        assertEquals(FieldValue.Check(true), fields[3].value)
        assertTrue(cv.sections[1].items.single().removable)
        assertFalse(cv.sections[0].items.single().removable)
    }

    @Test
    fun tailoredViewKeepsMarksOnFields() = runTest {
        val dto = apiJson.decodeFromString<TailoredViewDto>(tailoredJson())
        val cv = repository(FakeCvApi(tailored = dto)).tailored(9)

        assertEquals("Junior SOC Analyst", cv.title)
        assertEquals(listOf("Too long"), cv.problems)
        assertFalse(cv.canApprove)
        val item = cv.sections.single().items.single()
        assertEquals("Helpdesk", item.head)
        val mark = item.fields.single().marks.single()
        assertEquals(Zone.YELLOW, mark.zone)
        assertEquals(listOf("New words: SIEM"), mark.notes)
    }

    @Test
    fun unknownZoneIsRed() = runTest {
        val dto = apiJson.decodeFromString<TailoredViewDto>(tailoredJson(zone = "purple"))
        val cv = repository(FakeCvApi(tailored = dto)).tailored(9)

        assertEquals(
            Zone.RED,
            cv.sections.single().items.single().fields.single().marks.single().zone
        )
    }

    @Test
    fun importSendsBase64() = runTest {
        val api = FakeCvApi()

        repository(api).importCv("cv.pdf", ByteArray(100) { it.toByte() })

        val sent = api.sent.single()
        assertTrue(sent.startsWith("import cv.pdf AAECAwQF"))
        assertFalse(sent.contains("\n"))
    }

    @Test
    fun editSendsTheWebsValueShapes() = runTest {
        val api = FakeCvApi()
        val repository = repository(api)

        repository.editMaster(3, "goal", FieldValue.Text("Junior SOC"))
        repository.editMaster(3, "skills[0].tools", FieldValue.Lines(listOf("a", "b")))
        repository.editMaster(3, "skills[0].current", FieldValue.Check(false))
        repository.editMaster(3, "skills[0].level", FieldValue.Empty)

        assertEquals(
            listOf(
                "field 3 goal \"Junior SOC\"",
                "field 3 skills[0].tools [\"a\",\"b\"]",
                "field 3 skills[0].current \"false\"",
                "field 3 skills[0].level \"\""
            ),
            api.sent
        )
    }

    private val summaryJson = """
        {"state": {"requests": [{"id": 7, "kind": "cv_mirror", "status": "refused",
            "open": false, "message": "Over the cap.", "retry": true}],
            "notes": ["Approve the English draft first."]},
         "cvs": [{"id": 3, "language": "hu", "status": "approved", "sections": [
            {"name": "skills", "title": "Skills", "removable": true, "flag": null,
             "items": [{"path": "skills[0]", "title": "Linux · good", "subtitle": "",
                "fields": []}],
             "blank": {"path": "", "title": "", "subtitle": "", "fields": [
                {"path": "name", "label": "Name", "kind": "text", "value": null,
                 "choices": [], "flag": null}]}}]}]}
    """.trimIndent()

    @Test
    fun masterItemsHaveTheirLinesAndSectionsABlank() = runTest {
        val api = FakeCvApi(view = apiJson.decodeFromString<CvViewDto>(summaryJson))

        val state = repository(api).master()
        val section = state.cvs.single().sections.single()

        assertTrue(state.requests.single().retry)
        assertEquals(listOf("Approve the English draft first."), state.notes)

        assertEquals("Linux · good", section.items.single().head)
        assertEquals(listOf("name"), section.blank?.fields?.map { it.path })
    }

    @Test
    fun saveAndAddSendFieldNamesAndValues() = runTest {
        val api = FakeCvApi()
        val repository = repository(api)

        repository.saveItem(
            3,
            "experience[0]",
            mapOf(
                "title" to FieldValue.Text("Helpdesk"),
                "tasks" to FieldValue.Lines(listOf("a")),
                "current" to FieldValue.Check(true)
            )
        )
        repository.addItem(3, "skills", mapOf("level" to FieldValue.Empty))

        assertEquals(
            listOf(
                "item 3 experience[0] {title=\"Helpdesk\", tasks=[\"a\"], current=true}",
                "add 3 skills {level=null}"
            ),
            api.sent
        )
        assertEquals(2, repository.changes.value)
    }
}
