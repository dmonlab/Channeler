package com.dmonlab.channeler.data.media

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class UploadMediaPreparerTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun prunesStaleOrphanedUploadFilesWhilePreservingActiveRecentAndUnrelatedFiles() {
        val uploadDir = tempFolder.newFolder("post_uploads")
        val now = 10_000_000L
        val maxAge = 60_000L

        val staleOrphan = File(uploadDir, "upload_1.jpg").apply {
            writeText("old")
            setLastModified(now - maxAge - 1_000L)
        }
        val activeStale = File(uploadDir, "upload_2.jpg").apply {
            writeText("in-flight")
            setLastModified(now - maxAge - 1_000L)
        }
        val recentUpload = File(uploadDir, "upload_3.png").apply {
            writeText("fresh")
            setLastModified(now - 5_000L)
        }
        val unrelated = File(uploadDir, "keep_me.txt").apply {
            writeText("other")
            setLastModified(now - maxAge - 10_000L)
        }

        val deleted = pruneOrphanedUploadFiles(
            uploadDir = uploadDir,
            activeFiles = setOf(activeStale),
            nowMillis = now,
            maxAgeMillis = maxAge,
        )

        assertEquals(1, deleted)
        assertFalse(staleOrphan.exists())
        assertTrue(activeStale.exists())
        assertTrue(recentUpload.exists())
        assertTrue(unrelated.exists())
    }

    @Test
    fun startupPruneWithZeroMaxAgeRemovesAllInactiveUploadFiles() {
        val uploadDir = tempFolder.newFolder("post_uploads_startup")
        val now = 10_000_000L
        val orphan = File(uploadDir, "upload_99.webm").apply {
            writeText("leftover")
            setLastModified(now)
        }

        val deleted = pruneOrphanedUploadFiles(
            uploadDir = uploadDir,
            activeFiles = emptySet(),
            nowMillis = now,
            maxAgeMillis = 0L,
        )

        assertEquals(1, deleted)
        assertFalse(orphan.exists())
    }
}
