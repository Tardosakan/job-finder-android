package io.github.tardosakan.jobfinder.ui.detail

import io.github.tardosakan.jobfinder.data.network.JobDetailDto
import java.io.IOException
import kotlinx.serialization.SerializationException
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response

class JobDetailUiStateTest {
    private fun http(code: Int) =
        HttpException(Response.error<JobDetailDto>(code, "".toResponseBody()))

    @Test
    fun noNetworkIsLoadFailed() {
        assertEquals(DetailProblem.LoadFailed, problemOf(IOException("no route to host")))
    }

    @Test
    fun notFoundIsGone() {
        assertEquals(DetailProblem.Gone, problemOf(http(404)))
    }

    @Test
    fun otherServerErrorsAreLoadFailed() {
        assertEquals(DetailProblem.LoadFailed, problemOf(http(500)))
        assertEquals(DetailProblem.LoadFailed, problemOf(http(403)))
    }

    @Test
    fun badJsonIsLoadFailed() {
        assertEquals(DetailProblem.LoadFailed, problemOf(SerializationException("x")))
    }
}
