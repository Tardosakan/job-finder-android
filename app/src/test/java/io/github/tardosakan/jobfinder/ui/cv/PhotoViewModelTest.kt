package io.github.tardosakan.jobfinder.ui.cv

import io.github.tardosakan.jobfinder.MainDispatcherRule
import io.github.tardosakan.jobfinder.data.CvRepository
import io.github.tardosakan.jobfinder.data.FakeCvApi
import io.github.tardosakan.jobfinder.data.refusal
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PhotoViewModelTest {
    @get:Rule
    val rule = MainDispatcherRule()

    private val api = FakeCvApi(photo = byteArrayOf(1, 2, 3))

    private fun loaded(): PhotoViewModel = PhotoViewModel(CvRepository(api))

    @Test
    fun loadsThePhoto() = runTest(rule.dispatcher) {
        val viewModel = loaded()
        advanceTimeBy(1)
        assertArrayEquals(byteArrayOf(1, 2, 3), viewModel.uiState.value.photo)
    }

    @Test
    fun saveSendsBase64ThenReloads() = runTest(rule.dispatcher) {
        val viewModel = loaded()
        advanceTimeBy(1)
        api.photo = byteArrayOf(9, 9)

        viewModel.save(ByteArray(30))
        advanceTimeBy(1)

        assertEquals(listOf("photo 40"), api.sent) // 30 bytes are 40 base64 characters
        assertArrayEquals(byteArrayOf(9, 9), viewModel.uiState.value.photo)
    }

    @Test
    fun removeClearsPhoto() = runTest(rule.dispatcher) {
        val viewModel = loaded()
        advanceTimeBy(1)
        api.photo = null

        viewModel.remove()
        advanceTimeBy(1)

        assertEquals(listOf("remove photo"), api.sent)
        assertNull(viewModel.uiState.value.photo)
    }

    @Test
    fun tooBigFromServerShowsText() = runTest(rule.dispatcher) {
        val viewModel = loaded()
        advanceTimeBy(1)
        api.error = refusal(413, "This picture is too big (over 1 MB).")

        viewModel.save(ByteArray(30))
        advanceTimeBy(1)

        assertEquals("This picture is too big (over 1 MB).", viewModel.uiState.value.problem)
    }
}
