package com.amine.anvil.domain

/** One sleeve, assuming a 20 kg bar and matching pairs down to 1.25 kg. */
fun platesFor(total: Double): List<Double>? {
    if (!total.isFinite() || total !in 20.0..500.0 || total % 2.5 != 0.0) return null
    var side = (total - 20) / 2
    return buildList {
        for (size in listOf(20.0,15.0,10.0,5.0,2.5,1.25)) {
            while (side >= size) {
                add(size)
                side -= size
            }
        }
    }
}
