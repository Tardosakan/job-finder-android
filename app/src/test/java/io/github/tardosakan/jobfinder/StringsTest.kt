package io.github.tardosakan.jobfinder

import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import org.junit.Assert.assertEquals
import org.junit.Test
import org.w3c.dom.Element

/** Hungarian has every word English has, with the same placeholders (the iPhone design, Part 6). */
class StringsTest {
    /** One resource file: each name with its texts (a plural's per quantity), translatables only. */
    private fun read(folder: String): Map<String, Map<String, String>> {
        val file = File("src/main/res/$folder/strings.xml")
        val doc = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(file)
        val out = linkedMapOf<String, Map<String, String>>()
        val root = doc.documentElement
        for (i in 0 until root.childNodes.length) {
            val node = root.childNodes.item(i) as? Element ?: continue
            if (node.getAttribute("translatable") == "false") continue
            val name = node.getAttribute("name")
            out[name] = when (node.tagName) {
                "plurals" -> {
                    val items = node.getElementsByTagName("item")
                    (0 until items.length).associate {
                        val item = items.item(it) as Element
                        item.getAttribute("quantity") to item.textContent
                    }
                }

                else -> mapOf("" to node.textContent)
            }
        }
        return out
    }

    private val placeholder = Regex("""%(\d+\$)?[sd]""")

    @Test
    fun huHasEveryKey() {
        val en = read("values")
        val hu = read("values-hu")
        assertEquals(en.keys.sorted(), hu.keys.filter { it in en }.sorted())
        for ((name, texts) in en) {
            assertEquals(name, texts.keys, hu.getValue(name).keys)
        }
    }

    @Test
    fun placeholdersMatch() {
        val en = read("values")
        val hu = read("values-hu")
        for ((name, texts) in en) {
            for ((quantity, text) in texts) {
                val want = placeholder.findAll(text).map { it.value }.toSet()
                val got = placeholder.findAll(hu.getValue(name).getValue(quantity)).map {
                    it.value
                }.toSet()
                assertEquals("$name $quantity", want, got)
            }
        }
    }
}
