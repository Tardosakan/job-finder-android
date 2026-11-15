package io.github.tardosakan.jobfinder.model

/** Where a saved job's tailored CV stands, as the Saved row's corner icon shows it. */
enum class CvStage {
    /** No CV asked for yet: "Make CV". */
    NONE,

    /** The worker is writing it (queued or working). */
    MAKING,

    /** A draft waits to be checked: "Check CV". */
    READY,

    /** Approved, the PDF is being drawn again. */
    RENDERING,

    /** Approved: in the file picker, "View CV". */
    APPROVED,

    /** It failed, or the cost cap refused it: "Try again". */
    FAILED,

    /** Applied with it: the file is gone. */
    SENT
}

/**
 * A saved job's tailored CV.
 *
 * @property text why it failed (the server's words), for [CvStage.FAILED].
 * @property tailoredId the CV's id, once there is one (the check screen's key).
 * @property pdfName the PDF's file name, only when [CvStage.APPROVED].
 * @property pdfSize the PDF's bytes, likewise (the file picker reports it).
 * @property approvedAt when it was approved (the server's ISO time), likewise.
 */
data class CvState(
    val stage: CvStage = CvStage.NONE,
    val text: String? = null,
    val tailoredId: Long? = null,
    val pdfName: String? = null,
    val pdfSize: Long? = null,
    val approvedAt: String? = null
)
