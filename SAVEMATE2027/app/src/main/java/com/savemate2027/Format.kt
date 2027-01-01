package com.savemate2027

/**
 * Formats whole rupees with Indian digit grouping (3 then 2), e.g.
 * 100375 -> "1,00,375"; 66795 -> "66,795"; 100000 -> "1,00,000".
 *
 * A small explicit grouper is used instead of relying on the device locale,
 * so the formatting is identical on every phone.
 */
internal fun inrRupees(value: Int): String {
    if (value < 0) return "-" + inrRupees(-value)
    val digits = value.toString()
    if (digits.length <= 3) return digits
    val lastThree = digits.takeLast(3)
    val leading = digits.dropLast(3)
    val groupedLeading = leading.reversed().chunked(2).joinToString(",").reversed()
    return "$groupedLeading,$lastThree"
}
