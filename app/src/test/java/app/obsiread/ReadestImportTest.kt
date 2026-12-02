package app.obsiread

import app.obsiread.data.ReadestImport
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.security.MessageDigest

class ReadestImportTest {
    @Test fun library() {
        val books = ReadestImport.library(
            """[
              {"hash":"abc","format":"EPUB","title":"Dune","author":"Frank Herbert","groupName":"Sci-fi","readingStatus":"finished",
               "readingStatusUpdatedAt":1700000000000,"progress":[120,400],"createdAt":1,"updatedAt":1700000000001},
              {"hash":"gone","format":"EPUB","title":"Removed","author":"","deletedAt":1700000000000,"createdAt":1,"updatedAt":2},
              {"hash":"m1","format":"MOBI","title":"Old","author":"A","progress":null,"createdAt":1,"updatedAt":2}
            ]"""
        )
        assertEquals(listOf("abc", "m1"), books.map { it.hash })
        val dune = books[0]
        assertEquals("epub", dune.format)
        assertEquals("Sci-fi", dune.group)
        assertTrue(dune.finished)
        assertEquals(1700000000000, dune.finishedAt)
        assertEquals(120 to 400, dune.progress)
        assertNull(books[1].progress)
        assertTrue(ReadestImport.library("not json").isEmpty())
    }

    @Test fun place() {
        val p = ReadestImport.place("""{"schemaVersion":3,"progress":[5,50],"location":"epubcfi(/6/8!/4/2/1:0)","booknotes":[],"updatedAt":1700000000123}""")!!
        assertEquals("epubcfi(/6/8!/4/2/1:0)", p.location)
        assertEquals(5 to 50, p.progress)
        assertEquals(1700000000123, p.updatedAt)
        assertNull(ReadestImport.place("""{"updatedAt":0}"""))
    }

    @Test fun fraction() {
        assertEquals(0.0, ReadestImport.fraction(1 to 100)!!, 0.0001)
        assertEquals(0.5, ReadestImport.fraction(51 to 100)!!, 0.0001)
        assertNull(ReadestImport.fraction(0 to 0))
        assertNull(ReadestImport.fraction(null))
    }

    @Test fun word() {
        // Chapters at places 0, 2 and 3 with 100, 50 and 200 words. Place 1 was a blank page.
        val ch = listOf(0 to 100, 2 to 50, 3 to 200)
        assertEquals(0, ReadestImport.word(ch, 0, 0.0))
        assertEquals(125, ReadestImport.word(ch, 2, 0.5))
        assertEquals(100, ReadestImport.word(ch, 1, 0.7))
        assertEquals(350, ReadestImport.word(ch, 9, 0.5))
    }

    @Test fun fingerprint() {
        val f = File.createTempFile("book", ".epub")
        val bytes = ByteArray(20000) { (it * 31 % 251).toByte() }
        f.writeBytes(bytes)
        // Readest: 1 KB at 0, 1024, 4096, 16384 (the next, 65536, is past the end).
        val md = MessageDigest.getInstance("MD5")
        for (at in listOf(0, 1024, 4096, 16384)) md.update(bytes, at, minOf(1024, bytes.size - at))
        val want = md.digest().joinToString("") { "%02x".format(it) }
        assertTrue(want in ReadestImport.fingerprints(f))
        f.delete()
    }

    @Test fun nameKey() {
        assertEquals(ReadestImport.key("Dune: Messiah", "Frank Herbert"), ReadestImport.key("dune messiah", "FRANK  HERBERT"))
    }

    @Test fun notes() {
        val n = ReadestImport.notes(
            """{"booknotes":[
              {"id":"a1","type":"annotation","cfi":"epubcfi(/6/8!/4/2,/1:0,/1:9)","text":"Fear is the mind-killer","style":"highlight","color":"green","note":"","createdAt":10,"updatedAt":11},
              {"id":"a2","type":"annotation","cfi":"epubcfi(/6/8!/4/4)","text":"spice","style":"squiggly","color":"violet","note":"why?","createdAt":20,"updatedAt":21},
              {"id":"b1","type":"bookmark","cfi":"epubcfi(/6/10!/4/2/1:0)","text":"","note":"","createdAt":30,"updatedAt":31},
              {"id":"gone","type":"annotation","cfi":"x","text":"old","note":"","createdAt":1,"updatedAt":2,"deletedAt":5},
              {"id":"blank","type":"annotation","cfi":"x","text":"","note":"","createdAt":1,"updatedAt":2}
            ]}"""
        )
        assertEquals(listOf("a1", "a2", "b1"), n.map { it.id })
        assertEquals(2, n[0].color)
        assertEquals(0, n[0].style)
        assertEquals("Fear is the mind-killer", n[0].text)
        assertEquals(4, n[1].color)
        assertEquals(2, n[1].style)
        assertEquals("why?", n[1].note)
        assertTrue(n[2].bookmark)
        assertEquals(30, n[2].createdAt)
        assertTrue(ReadestImport.notes("""{"updatedAt":1}""").isEmpty())
        assertEquals(0, ReadestImport.color("#ff00aa"))
    }

    @Test fun mergeNote() {
        assertEquals("from readest", ReadestImport.mergeNote("", " from readest "))
        assertEquals("mine", ReadestImport.mergeNote("mine", ""))
        assertEquals("mine and from readest", ReadestImport.mergeNote("mine and from readest", "from readest"))
        assertEquals("mine\n\nfrom readest", ReadestImport.mergeNote("mine", "from readest"))
    }
}
