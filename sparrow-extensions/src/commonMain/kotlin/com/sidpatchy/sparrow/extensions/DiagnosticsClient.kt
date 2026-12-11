package com.sidpatchy.sparrow.extensions

import com.sidpatchy.sparrow.opensubsonic.OpenSubsonicClient
import kotlinx.serialization.Serializable

@Serializable
data class DiagnosticSubmission(
    val id: String,
    val device: String,
    val platform: String,
    val build: String,
    val route: String,
    val reason: String,
    val occurredAt: Long,
    val lines: List<String>,
)

@Serializable
data class DiagnosticReceipt(val accepted: Boolean, val retryAfterSeconds: Int = 0)

@Serializable
data class DiagnosticReport(
    val id: String,
    val listener: String,
    val device: String,
    val platform: String,
    val build: String,
    val route: String,
    val reason: String,
    val occurredAt: Long,
    val receivedAt: Long,
    val lines: List<String> = emptyList(),
)

@Serializable
private data class DiagnosticReports(val report: List<DiagnosticReport> = emptyList())

/** Optional sparrowDiagnostics v1. Only submit after the listener has explicitly opted in. */
class DiagnosticsClient(private val subsonic: OpenSubsonicClient) {
    /** Reuse the same submission ID and contents when retrying. */
    suspend fun submit(report: DiagnosticSubmission): DiagnosticReceipt = with(subsonic) {
        call("reportSparrowDiagnostic", listOf("report" to json.encodeToString(report)), write = true)
            .field("diagnosticReceipt")
    }

    /** Administrator only. Results omit the timeline until the report is opened. */
    suspend fun reports(limit: Int = 25, offset: Int = 0): List<DiagnosticReport> = with(subsonic) {
        require(limit in 1..100 && offset in 0..256)
        call("getSparrowDiagnosticReports", listOf("limit" to "$limit", "offset" to "$offset"))
            .field<DiagnosticReports>("diagnosticReports").report
    }

    /** Administrator only. */
    suspend fun report(id: String): DiagnosticReport = with(subsonic) {
        call("getSparrowDiagnosticReport", listOf("id" to id)).field("diagnosticReport")
    }
}
