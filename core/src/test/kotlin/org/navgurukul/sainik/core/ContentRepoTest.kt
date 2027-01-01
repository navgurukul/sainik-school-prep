package org.navgurukul.sainik.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.io.IOException

class ContentRepoTest {
    @get:Rule val tmp = TemporaryFolder()
    private val names = listOf("a.csv", "b.csv")
    private val urls = names.associateWith { "https://sheet/$it" }
    private val web = mutableMapOf("https://sheet/a.csv" to "id\na1", "https://sheet/b.csv" to "id\nb1")

    private fun repo(version: String = "1") = ContentRepo(
        tmp.root, version, names,
        bundled = { "id\nbundled" },
        isGood = { files -> files.values.all { Csv.records(it).isNotEmpty() } },
        fetch = { web[it] ?: throw IOException("offline") },
    )

    @Test fun `uses the content inside the app until something is downloaded`() =
        assertEquals("id\nbundled", repo().load()["a.csv"])

    @Test fun `a good refresh is saved and survives a restart`() {
        assertTrue(repo().refresh(urls))
        assertEquals(mapOf("a.csv" to "id\na1", "b.csv" to "id\nb1"), repo().load())
    }

    @Test fun `offline keeps the last good copy`() {
        repo().refresh(urls)
        web.clear()
        assertFalse(repo().refresh(urls))
        assertEquals("id\na1", repo().load()["a.csv"])
    }

    @Test fun `one missing, empty or header-only file changes nothing`() {
        repo().refresh(urls)
        web["https://sheet/a.csv"] = "id\na2"
        for (bad in listOf(null, "", "id\n")) {
            if (bad == null) web.remove("https://sheet/b.csv") else web["https://sheet/b.csv"] = bad
            assertFalse(repo().refresh(urls))
            assertEquals("id\na1", repo().load()["a.csv"])
        }
    }

    @Test fun `a check that throws counts as bad content`() {
        val r = ContentRepo(tmp.root, "1", names, { "id\nbundled" }, { error("broken") }, { "id\nx" })
        assertFalse(r.refresh(urls))
        assertEquals("id\nbundled", r.load()["a.csv"])
    }

    @Test fun `same content again is not a change`() {
        assertTrue(repo().refresh(urls))
        assertFalse(repo().refresh(urls))
    }

    @Test fun `an app update goes back to its own content`() {
        repo("1").refresh(urls)
        assertEquals("id\nbundled", repo("2").load()["a.csv"])
    }

    @Test fun `a damaged download falls back to the content inside the app`() {
        repo().refresh(urls)
        File(tmp.root, "live/b.csv").delete()
        assertEquals("id\nbundled", repo().load()["a.csv"])
    }

    @Test fun `an interrupted swap still finds the old copy`() {
        repo().refresh(urls)
        File(tmp.root, "live").renameTo(File(tmp.root, "old"))
        assertEquals("id\na1", repo().load()["a.csv"])
    }

    @Test(expected = IOException::class) fun `plain http is refused`() { ContentRepo.download("http://example.org/a.csv") }
}
