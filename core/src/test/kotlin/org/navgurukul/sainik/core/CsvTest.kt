package org.navgurukul.sainik.core

import org.junit.Assert.assertEquals
import org.junit.Test

class CsvTest {
    @Test fun `quotes, commas, line breaks and Hindi`() = assertEquals(
        listOf(mapOf("id" to "1", "text" to "एक, \"दो\"\nतीन")),
        Csv.records("﻿id,text\r\n1,\"एक, \"\"दो\"\"\nतीन\"\r\n\r\n"),
    )

    @Test fun `missing cells read as empty`() =
        assertEquals(listOf(mapOf("id" to "1", "text" to "")), Csv.records("id,text\n1"))

    @Test fun `an empty file has no records`() = assertEquals(emptyList<Map<String, String>>(), Csv.records(""))
}
