package com.dmonlab.channeler.data.mapper

import com.dmonlab.channeler.data.remote.FourChanUrls
import com.dmonlab.channeler.data.remote.dto.PostDto
import com.dmonlab.channeler.data.remote.dto.ThreadResponseDto
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MapperTest {

    private val moshi: Moshi = Moshi.Builder()
        .add(KotlinJsonAdapterFactory())
        .build()

    @Test
    fun mapsCatalogThreadFieldsAttachmentAndExcerpt() {
        val dto = moshi.adapter(PostDto::class.java).fromJson(
            """
            {
              "no": 123,
              "now": "12/14/26(Mon)20:05:30",
              "name": "Anonymous",
              "sub": "/pcbg/- PC Building &amp; General",
              "com": "<span class=\"quote\">&gt;be me</span><br>Hello world",
              "filename": "image",
              "ext": ".png",
              "tim": 1745612650141,
              "time": 1745612650,
              "fsize": 301273,
              "w": 535,
              "h": 420,
              "tn_w": 250,
              "tn_h": 196,
              "sticky": 1,
              "closed": 1,
              "archived": 1,
              "replies": 64,
              "images": 12,
              "last_modified": 1745612922,
              "unknown_field": "ignored"
            }
            """.trimIndent(),
        )!!

        val thread = CatalogMapper().toDomain("g", dto)

        assertEquals("g", thread.boardCode)
        assertEquals(123L, thread.threadId)
        assertEquals("Anonymous", thread.authorName)
        assertEquals("/pcbg/- PC Building & General", thread.subject)
        assertEquals(">be me Hello world", thread.commentExcerpt)
        assertEquals(64, thread.replies)
        assertEquals(12, thread.images)
        assertEquals(1745612650L, thread.createdAtSeconds)
        assertEquals(1745612922L, thread.lastModifiedSeconds)
        assertTrue(thread.isSticky)
        assertTrue(thread.isClosed)
        assertTrue(thread.isArchived)
        assertFalse(thread.isSpoiler)

        val attachment = thread.attachment
        assertNotNull(attachment)
        attachment!!
        assertEquals(1745612650141L, attachment.tim)
        assertEquals(".png", attachment.ext)
        assertEquals(535, attachment.width)
        assertEquals(420, attachment.height)
        assertEquals(250, attachment.thumbnailWidth)
        assertEquals(196, attachment.thumbnailHeight)
        assertEquals(301273L, attachment.fileSizeBytes)
        assertEquals("image.png", attachment.fileName)
        assertEquals(false, attachment.isVideo)

        assertEquals(
            "https://i.4cdn.org/g/1745612650141s.jpg",
            FourChanUrls.thumbnailUrl("g", attachment),
        )
        assertEquals(
            "https://i.4cdn.org/g/1745612650141.png",
            FourChanUrls.mediaUrl("g", attachment),
        )
    }

    @Test
    fun threadMapperReturnsNullForEmptyPosts() {
        assertNull(ThreadMapper().toDomain("g", 1L, ThreadResponseDto(emptyList())))
    }

    @Test
    fun threadMapperKeepsOpFirstAndSortsRepliesChronologically() {
        val dto = moshi.adapter(ThreadResponseDto::class.java).fromJson(
            """
            {
              "posts": [
                {"no": 100, "time": 1000, "name": "Anonymous", "com": "OP", "replies": 3, "images": 1},
                {"no": 103, "resto": 100, "time": 1020, "com": "third"},
                {"no": 101, "resto": 100, "time": 1005, "com": "first reply"},
                {"no": 102, "resto": 100, "time": 1010, "com": "second reply"}
              ]
            }
            """.trimIndent(),
        )!!

        val thread = ThreadMapper().toDomain("g", 100L, dto)
        assertNotNull(thread)
        thread!!
        assertEquals("g", thread.boardCode)
        assertEquals(100L, thread.threadId)
        assertTrue(thread.op.isOp)
        assertEquals(100L, thread.op.postId)
        assertEquals(listOf(101L, 102L, 103L), thread.replies.map { it.postId })
        assertEquals(listOf(100L, 101L, 102L, 103L), thread.posts.map { it.postId })
        assertEquals(3, thread.replies.size)
        assertFalse(thread.replies.first().isOp)
    }

    @Test
    fun mapsBoardsWithCategoryAndNsfwFlags() {
        val mapper = BoardMapper()
        val tech = mapper.toDomain(
            com.dmonlab.channeler.data.remote.dto.BoardDto(
                board = "g",
                title = "Technology",
                wsBoard = 1,
                metaDescription = "&quot;/g/ - Technology&quot; is 4chan's tech board.",
                isArchived = 0,
            ),
        )
        assertNotNull(tech)
        tech!!
        assertEquals("Technology", tech.name)
        assertEquals("Technology", tech.category)
        assertFalse(tech.isNsfw)
        assertEquals("\"/g/ - Technology\" is 4chan's tech board.", tech.description)

        val adult = mapper.toDomain(
            com.dmonlab.channeler.data.remote.dto.BoardDto(
                board = "s",
                title = "Sexy Beautiful Women",
                wsBoard = 0,
            ),
        )
        assertNotNull(adult)
        adult!!
        assertTrue(adult.isNsfw)
        assertEquals("Adult", adult.category)
    }
}
