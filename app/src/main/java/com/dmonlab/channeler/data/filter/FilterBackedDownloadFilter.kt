package com.dmonlab.channeler.data.filter

import com.dmonlab.channeler.data.media.DownloadDecision
import com.dmonlab.channeler.data.media.DownloadFilterHook
import com.dmonlab.channeler.data.media.MediaDownloadRequest
import com.dmonlab.channeler.data.repository.FilterRuleRepository
import com.dmonlab.channeler.domain.filter.FilterEngine
import kotlinx.coroutines.CancellationException

/**
 * Milestone 4 [DownloadFilterHook] backed by persisted filter rules.
 *
 * Runs before any media network request (single downloads and batch downloads both go
 * through [com.dmonlab.channeler.data.media.NetworkMediaDownloader]). A rule with
 * action Hide or Collapse skips the file; Highlight rules never block a download.
 */
class FilterBackedDownloadFilter(
    private val ruleRepository: FilterRuleRepository,
) : DownloadFilterHook {

    override suspend fun evaluate(request: MediaDownloadRequest): DownloadDecision {
        val rules = try {
            ruleRepository.getEnabledRules()
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (_: Exception) {
            // A persistence failure must never break downloads; default to allowing the file.
            return DownloadDecision.Allow
        }

        val verdict = FilterEngine(rules).evaluateMedia(request)
        val effectiveAction = verdict.effectiveAction
        if (effectiveAction != FilterAction.HIDE && effectiveAction != FilterAction.COLLAPSE) {
            return DownloadDecision.Allow
        }

        val matchingRule = verdict.matches.firstOrNull { it.action == effectiveAction }
        val reason = verdict.matchedRuleNames
            .takeIf { it.isNotEmpty() }
            ?.joinToString(", ")
            ?.let { names -> "Filtered by rule: $names" }

        return DownloadDecision.Skip(
            reason = reason,
            ruleId = matchingRule?.ruleId?.toString(),
        )
    }
}
