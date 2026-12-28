package ru.vsu.cs.schedule.data.xlsx

/** Прямоугольник объединённых ячеек, строки и столбцы с 1. */
data class CellRange(val top: Int, val left: Int, val bottom: Int, val right: Int) {
    val height: Int get() = bottom - top + 1

    companion object {
        /** "BK26:BQ27" -> CellRange(26, 63, 27, 69) */
        fun parse(ref: String): CellRange {
            val parts = ref.split(':')
            val (r1, c1) = CellAddress.parse(parts[0])
            val (r2, c2) = if (parts.size > 1) CellAddress.parse(parts[1]) else r1 to c1
            return CellRange(minOf(r1, r2), minOf(c1, c2), maxOf(r1, r2), maxOf(c1, c2))
        }
    }
}

object CellAddress {
    /** "BP28" -> (28, 68) */
    fun parse(address: String): Pair<Int, Int> {
        var col = 0
        var i = 0
        while (i < address.length && address[i].isLetter()) {
            col = col * 26 + (address[i].uppercaseChar() - 'A' + 1)
            i++
        }
        val row = address.substring(i).toInt()
        return row to col
    }

    fun columnIndex(letters: String): Int = parse(letters + "1").second
}

/**
 * Лист Excel в виде сетки строк.
 * [raw] — значение только из самой ячейки,
 * [value] — с учётом объединений: любая клетка внутри объединения
 * возвращает значение его левой верхней ячейки.
 */
class SheetGrid(
    private val cells: Map<Long, String>,
    val merges: List<CellRange>,
) {
    private val mergeIndex: Map<Long, CellRange> = buildMap {
        for (range in merges) {
            for (r in range.top..range.bottom) {
                for (c in range.left..range.right) put(key(r, c), range)
            }
        }
    }

    val maxRow: Int = maxOf(
        cells.keys.maxOfOrNull { (it shr 20).toInt() } ?: 0,
        merges.maxOfOrNull { it.bottom } ?: 0,
    )
    val maxCol: Int = maxOf(
        cells.keys.maxOfOrNull { (it and 0xFFFFF).toInt() } ?: 0,
        merges.maxOfOrNull { it.right } ?: 0,
    )

    fun raw(row: Int, col: Int): String? = cells[key(row, col)]?.takeIf { it.isNotBlank() }

    fun value(row: Int, col: Int): String? {
        val range = mergeIndex[key(row, col)] ?: return raw(row, col)
        return raw(range.top, range.left)
    }

    fun mergeAt(row: Int, col: Int): CellRange? = mergeIndex[key(row, col)]

    companion object {
        fun key(row: Int, col: Int): Long = (row.toLong() shl 20) or col.toLong()

        /** Удобный конструктор для тестов: mapOf("A1" to "текст"). */
        fun of(values: Map<String, String>, merges: List<String> = emptyList()): SheetGrid =
            SheetGrid(
                cells = values.mapKeys { (address, _) ->
                    val (r, c) = CellAddress.parse(address)
                    key(r, c)
                },
                merges = merges.map(CellRange::parse),
            )
    }
}
