package ru.vsu.cs.schedule.data.xlsx

import org.xml.sax.Attributes
import org.xml.sax.InputSource
import org.xml.sax.helpers.DefaultHandler
import java.io.ByteArrayInputStream
import java.util.zip.ZipInputStream
import javax.xml.parsers.SAXParserFactory

/**
 * Минимальный читатель .xlsx без сторонних библиотек.
 *
 * xlsx — это zip-архив с XML-файлами внутри. Нам нужны:
 *  - xl/workbook.xml и xl/_rels/workbook.xml.rels — список листов и пути к ним;
 *  - xl/sharedStrings.xml — общая таблица строк (ячейки ссылаются на неё по индексу);
 *  - xl/worksheets/sheetN.xml — сами ячейки и объединения (mergeCell).
 *
 * Используется SAX-парсер: он есть и в Android, и в обычной JVM,
 * поэтому этот класс можно проверять обычными юнит-тестами.
 */
class XlsxReader {

    /** Читает все листы, имя которых подходит под [sheetFilter]. */
    fun readSheets(bytes: ByteArray, sheetFilter: (String) -> Boolean): Map<String, SheetGrid> {
        val files = unzip(bytes)
        val sharedStrings = files["xl/sharedStrings.xml"]?.let(::parseSharedStrings).orEmpty()
        val relations = files["xl/_rels/workbook.xml.rels"]?.let(::parseRelations).orEmpty()
        val sheets = files["xl/workbook.xml"]?.let(::parseWorkbook)
            ?: throw XlsxFormatException("В файле нет xl/workbook.xml")

        return sheets
            .filter { (name, _) -> sheetFilter(name) }
            .mapNotNull { (name, relationId) ->
                val target = relations[relationId] ?: return@mapNotNull null
                val path = if (target.startsWith("/")) target.drop(1) else "xl/$target"
                val xml = files[path] ?: return@mapNotNull null
                name to parseSheet(xml, sharedStrings)
            }
            .toMap()
    }

    private fun unzip(bytes: ByteArray): Map<String, ByteArray> {
        val result = HashMap<String, ByteArray>()
        ZipInputStream(ByteArrayInputStream(bytes)).use { zip ->
            while (true) {
                val entry = zip.nextEntry ?: break
                val name = entry.name
                if (!entry.isDirectory && name.startsWith("xl/") &&
                    (name.endsWith(".xml") || name.endsWith(".rels"))
                ) {
                    result[name] = zip.readBytes()
                }
            }
        }
        if (result.isEmpty()) throw XlsxFormatException("Файл не похож на xlsx")
        return result
    }

    private fun parseWorkbook(xml: ByteArray): List<Pair<String, String>> {
        val sheets = mutableListOf<Pair<String, String>>()
        parse(xml, object : DefaultHandler() {
            override fun startElement(uri: String?, localName: String?, qName: String, attrs: Attributes) {
                if (qName.local() == "sheet") {
                    val name = attrs.find("name") ?: return
                    val id = attrs.find("id") ?: return
                    sheets += name to id
                }
            }
        })
        return sheets
    }

    private fun parseRelations(xml: ByteArray): Map<String, String> {
        val map = HashMap<String, String>()
        parse(xml, object : DefaultHandler() {
            override fun startElement(uri: String?, localName: String?, qName: String, attrs: Attributes) {
                if (qName.local() == "Relationship") {
                    val id = attrs.find("Id") ?: return
                    val target = attrs.find("Target") ?: return
                    map[id] = target
                }
            }
        })
        return map
    }

    private fun parseSharedStrings(xml: ByteArray): List<String> {
        val strings = ArrayList<String>()
        parse(xml, object : DefaultHandler() {
            private val current = StringBuilder()
            private var inText = false
            private var inPhonetic = false

            override fun startElement(uri: String?, localName: String?, qName: String, attrs: Attributes) {
                when (qName.local()) {
                    "si" -> current.setLength(0)
                    "rPh" -> inPhonetic = true
                    "t" -> inText = !inPhonetic
                }
            }

            override fun endElement(uri: String?, localName: String?, qName: String) {
                when (qName.local()) {
                    "si" -> strings += current.toString()
                    "rPh" -> inPhonetic = false
                    "t" -> inText = false
                }
            }

            override fun characters(ch: CharArray, start: Int, length: Int) {
                if (inText) current.append(ch, start, length)
            }
        })
        return strings
    }

    private fun parseSheet(xml: ByteArray, sharedStrings: List<String>): SheetGrid {
        val cells = HashMap<Long, String>()
        val merges = ArrayList<CellRange>()

        parse(xml, object : DefaultHandler() {
            private var cellRef: String? = null
            private var cellType: String? = null
            private val text = StringBuilder()
            private var collecting = false

            override fun startElement(uri: String?, localName: String?, qName: String, attrs: Attributes) {
                when (qName.local()) {
                    "c" -> {
                        cellRef = attrs.find("r")
                        cellType = attrs.find("t")
                        text.setLength(0)
                    }
                    "v", "t" -> collecting = cellRef != null
                    "mergeCell" -> attrs.find("ref")?.let { merges += CellRange.parse(it) }
                }
            }

            override fun endElement(uri: String?, localName: String?, qName: String) {
                when (qName.local()) {
                    "v", "t" -> collecting = false
                    "c" -> {
                        val ref = cellRef
                        if (ref != null && text.isNotEmpty()) {
                            val raw = text.toString()
                            val value = if (cellType == "s") {
                                sharedStrings.getOrNull(raw.trim().toInt()) ?: ""
                            } else {
                                raw
                            }
                            val (row, col) = CellAddress.parse(ref)
                            cells[SheetGrid.key(row, col)] = value
                        }
                        cellRef = null
                    }
                }
            }

            override fun characters(ch: CharArray, start: Int, length: Int) {
                if (collecting) text.append(ch, start, length)
            }
        })
        return SheetGrid(cells, merges)
    }

    private fun parse(xml: ByteArray, handler: DefaultHandler) {
        val factory = SAXParserFactory.newInstance()
        runCatching { factory.setFeature("http://xml.org/sax/features/external-general-entities", false) }
        factory.newSAXParser().parse(InputSource(ByteArrayInputStream(xml)), handler)
    }

    /** "x:sheet" -> "sheet": убираем префикс пространства имён, если он есть. */
    private fun String.local(): String = substringAfter(':')

    private fun Attributes.find(name: String): String? {
        for (i in 0 until length) {
            if (getQName(i).local() == name) return getValue(i)
        }
        return null
    }
}

class XlsxFormatException(message: String) : Exception(message)
