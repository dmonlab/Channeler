package com.dmonlab.channeler.data.filter

import com.dmonlab.channeler.data.media.DownloadDecision
import com.dmonlab.channeler.data.media.DownloadFilterHook
import com.dmonlab.channeler.data.media.MediaDownloadRequest
import kotlinx.coroutines.CancellationException

/**
 * Wraps the filter-rule hook with archive media policy.
 *
 * Content filter rules always run first (so a filtered attachment keeps its rule-based
 * skip reason). Afterwards, when text-only archive mode is enabled and the attachment
 * belongs to a watched/archived thread, the download is skipped. Thread and post archive
 * records remain intact and batch downloads go through the same hook.
 */
class ArchivePolicyDownloadFilter(
    private val delegate: DownloadFilterHook,
    private val isTextOnlyArchiveMode: () -> Boolean,
    private val isThreadArchived: suspend (boardCode: String, threadId: Long) -> Boolean,
) : DownloadFilterHook {

    override suspend fun evaluate(request: MediaDownloadRequest): DownloadDecision {
        val baseDecision = try {
            delegate.evaluate(request)
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (_: Exception) {
            // A misbehaving delegate must not break downloads; continue with policy check.
            DownloadDecision.Allow
        }
        if (baseDecision is DownloadDecision.Skip) return baseDecision

        if (!isTextOnlyArchiveMode()) return DownloadDecision.Allow

        val threadId = request.threadId ?: return DownloadDecision.Allow
        val archived = try {
            isThreadArchived(request.boardCode, threadId)
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (_: Exception) {
            false
        }
        if (!archived) return DownloadDecision.Allow

        return DownloadDecision.Skip(reason = TEXT_ONLY_SKIP_REASON)
    }

    companion object {
        const val TEXT_ONLY_SKIP_REASON = "Text-only archive mode"
    }
}
