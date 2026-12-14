package io.github.tardosakan.jobfinder.data.network

import io.github.tardosakan.jobfinder.data.toApplyDetails
import io.github.tardosakan.jobfinder.data.toApplyKit
import io.github.tardosakan.jobfinder.data.toInDto
import io.github.tardosakan.jobfinder.data.toSavedJob
import io.github.tardosakan.jobfinder.model.ApplyDetails
import io.github.tardosakan.jobfinder.model.ApplyRoute
import io.github.tardosakan.jobfinder.model.KitField
import io.github.tardosakan.jobfinder.model.SalaryMode
import io.github.tardosakan.jobfinder.model.StartMode
import java.time.LocalDate
import kotlinx.coroutines.test.runTest
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/** Apply's calls against a local HTTP server (MockWebServer): made-up jobs, never the Asus. */
class ApplyApiTest {
    private val server = MockWebServer()
    private lateinit var api: FeedApi

    @Before
    fun setUp() {
        server.start()
        api = createFeedApi(server.url("/").toString())
    }

    @After
    fun tearDown() {
        server.close()
    }

    private fun answer(body: String) {
        server.enqueue(
            MockResponse
                .Builder()
                .addHeader("Content-Type", "application/json")
                .body(body)
                .build()
        )
    }

    @Test
    fun parsesTheKit() = runTest {
        answer(KIT_JSON)
        val kit = api.applyKit(11).toApplyKit()
        assertEquals("/api/decisions/11/apply", server.takeRequest().target)
        assertEquals(11L, kit.decisionId)
        assertEquals(ApplyRoute.EMAIL, kit.route)
        assertFalse(kit.chosen)
        assertEquals("hr@example.com", kit.email)
        assertEquals("Rendszergazda – Minta Péter", kit.subject)
        assertEquals(5L, kit.tailoredId)
        assertEquals("CV_Minta_Kft_Rendszergazda.pdf", kit.pdfName)
        assertEquals(
            listOf(
                KitField("name", "Név", "Minta Péter"),
                KitField(
                    "salary",
                    "Bérigény",
                    "650 000 Ft",
                    "6 hasonló hirdetés többségénél magasabb"
                )
            ),
            kit.fields
        )
        assertTrue(kit.hasCv)
    }

    @Test
    fun aKitWithNoApprovedCvHasNone() = runTest {
        answer(
            """
            {"decision_id": 12, "route": "form", "chosen": true, "url": "", "email": null,
             "subject": "Operátor", "body": "", "tailored_id": null, "pdf_name": null,
             "pdf_url": null, "fields": []}
            """.trimIndent()
        )
        val kit = api.applyKit(12).toApplyKit()
        assertEquals(ApplyRoute.FORM, kit.route)
        assertTrue(kit.chosen)
        assertNull(kit.email)
        assertFalse(kit.hasCv)
    }

    @Test
    fun anUnknownRouteIsForm() {
        // A newer server's route must not break the app: Form works for every job.
        val kit = ApplyKitDto(decisionId = 1, route = "fax").toApplyKit()
        assertEquals(ApplyRoute.FORM, kit.route)
    }

    @Test
    fun aRouteChangeSendsTheRoute() = runTest {
        answer(KIT_JSON)
        api.route(11, RouteInDto("quick"))
        val request = server.takeRequest()
        assertEquals("POST", request.method)
        assertEquals("/api/decisions/11/route", request.target)
        assertTrue(request.headers["Content-Type"].orEmpty().startsWith("application/json"))
        assertEquals("""{"route":"quick"}""", request.body!!.utf8())
    }

    @Test
    fun letTheAppPickSendsNull() = runTest {
        // The server needs the key: a missing "route" would be a 422.
        answer(KIT_JSON)
        api.route(11, RouteInDto(null))
        assertEquals("""{"route":null}""", server.takeRequest().body!!.utf8())
    }

    @Test
    fun savedRowsCarryTheirRoute() = runTest {
        answer(
            """
            {"jobs": [
              {"decision_id": 31, "posting_id": 12, "title": "Rendszergazda", "meta": "",
               "score": 3, "stage": "open", "applied": null, "url": "https://example.com/12",
               "route": "quick"},
              {"decision_id": 30, "posting_id": 7, "title": "Operátor", "meta": "",
               "score": 0, "stage": "open", "applied": null, "url": "https://example.com/7",
               "route": "pigeon"},
              {"decision_id": 29, "posting_id": 6, "title": "Helpdesk", "meta": "",
               "score": 0, "stage": "open", "applied": null, "url": "https://example.com/6"}
            ]}
            """.trimIndent()
        )
        val routes = api.saved().jobs.map { it.toSavedJob().route }
        // An unknown route and a missing one (an older server) are Form.
        assertEquals(listOf(ApplyRoute.QUICK, ApplyRoute.FORM, ApplyRoute.FORM), routes)
    }

    @Test
    fun aFieldWithNoNoteHasAnEmptyOne() {
        // An older server sends no note.
        val dto = apiJson.decodeFromString<KitFieldDto>(
            """{"key": "start_date", "label": "Kezdés", "value": "2026.12.15."}"""
        )
        assertEquals("", dto.note)
        assertEquals("", dto.headline)
        assertEquals("", dto.reference)
    }

    @Test
    fun aSalaryFieldBringsItsHeadlineAndReference() {
        val dto = apiJson.decodeFromString<KitFieldDto>(
            """{"key": "salary", "label": "Bér", "value": "700 000 Ft bruttó/hó",
               "headline": "≈ 470 000 Ft nettó/hó", "reference": "KSH 2025"}"""
        )
        assertEquals("≈ 470 000 Ft nettó/hó", dto.headline)
        assertEquals("KSH 2025", dto.reference)
    }

    @Test
    fun applyDetailsSendOnlyTheirFields() = runTest {
        answer(
            """
            {"cv_after_like": true, "pay_period": "month", "language": "hu",
             "apply_salary": "650 000 Ft", "apply_start": "2 hét", "apply_sign_off": "",
             "apply_salary_mode": "fixed", "apply_start_mode": "date",
             "apply_start_weeks": 4, "apply_start_date": "2027-01-04"}
            """.trimIndent()
        )
        val sent = ApplyDetails(
            salary = "650 000 Ft",
            start = "2 hét",
            salaryMode = SalaryMode.FIXED,
            startMode = StartMode.DATE,
            startWeeks = 4,
            startDate = LocalDate.of(2027, 1, 4)
        )
        val answer = api.saveApplyDetails(sent.toInDto()).toApplyDetails()
        assertEquals(
            """{"apply_salary":"650 000 Ft","apply_start":"2 hét","apply_sign_off":"",""" +
                """"apply_salary_mode":"fixed","apply_start_mode":"date",""" +
                """"apply_start_weeks":4,"apply_start_date":"2027-01-04"}""",
            server.takeRequest().body!!.utf8()
        )
        assertEquals(sent, answer)
    }

    @Test
    fun noDaySendsNullSoTheServerKeepsItsOwn() {
        val body = apiJson.encodeToString(ApplyDetails().toInDto())
        assertTrue(body, body.endsWith(""""apply_start_weeks":2,"apply_start_date":null}"""))
    }

    @Test
    fun settingsFromAnOlderServerHaveEmptyDetailsAndTheDefaults() = runTest {
        answer("""{"cv_after_like": false, "pay_period": "month", "language": "en"}""")
        val settings = api.settings()
        assertEquals("", settings.applySalary)
        assertEquals("", settings.applySignOff)
        assertEquals(ApplyDetails(), settings.toApplyDetails())
        assertFalse(settings.autoApproveCv) // no auto_approve_cv: off
    }

    @Test
    fun settingsParseTheAutomaticApproval() = runTest {
        answer("""{"cv_after_like": false, "pay_period": "month", "auto_approve_cv": true}""")
        assertTrue(api.settings().autoApproveCv)
    }

    @Test
    fun theAutomaticApprovalSendsOnlyItsField() = runTest {
        answer("""{"cv_after_like": true, "pay_period": "month", "auto_approve_cv": true}""")
        val answer = api.saveAutoApproveCv(AutoApproveCvInDto(true))
        val request = server.takeRequest()
        assertEquals("POST", request.method)
        assertEquals("/api/settings", request.target)
        assertEquals("""{"auto_approve_cv":true}""", request.body!!.utf8())
        assertTrue(answer.autoApproveCv)
    }

    @Test
    fun unknownModesAndBadValuesFallBackToTheDefaults() {
        val details = SettingsDto(
            cvAfterLike = false,
            payPeriod = "month",
            applySalaryMode = "auction",
            applyStartMode = "someday",
            applyStartWeeks = 99,
            applyStartDate = "next spring"
        ).toApplyDetails()
        assertEquals(SalaryMode.SUGGEST, details.salaryMode)
        assertEquals(StartMode.TEXT, details.startMode)
        assertEquals(2, details.startWeeks)
        assertNull(details.startDate)
    }

    private companion object {
        val KIT_JSON =
            """
            {"decision_id": 11, "route": "email", "chosen": false,
             "url": "https://example.com/apply/11", "email": "hr@example.com",
             "subject": "Rendszergazda – Minta Péter", "body": "Tisztelt Hölgyem / Uram!",
             "tailored_id": 5, "pdf_name": "CV_Minta_Kft_Rendszergazda.pdf",
             "pdf_url": "/cv/tailored/5/pdf",
             "fields": [{"key": "name", "label": "Név", "value": "Minta Péter"},
                        {"key": "salary", "label": "Bérigény", "value": "650 000 Ft",
                         "note": "6 hasonló hirdetés többségénél magasabb"}]}
            """.trimIndent()
    }
}
