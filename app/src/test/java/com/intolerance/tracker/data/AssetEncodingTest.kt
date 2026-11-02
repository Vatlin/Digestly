package com.intolerance.tracker.data

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** A UTF-8 byte order mark breaks stock JSON parsers, so no bundled asset may start with one. */
class AssetEncodingTest {

    @Test
    fun noJsonAssetStartsWithAByteOrderMark() {
        val withBom = File("src/main/assets").walkTopDown()
            .filter { it.isFile && it.extension == "json" }
            .filter { file ->
                val head = file.inputStream().use { stream -> ByteArray(3).also { stream.read(it) } }
                head[0] == 0xEF.toByte() && head[1] == 0xBB.toByte() && head[2] == 0xBF.toByte()
            }
            .map { it.path }
            .toList()
        assertTrue("JSON assets with a BOM: $withBom", withBom.isEmpty())
    }
}
