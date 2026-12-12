package com.slate.launcher

/** Move visible shortcuts between visible slots, preserving positions of hidden or missing apps. */
internal fun moveVisibleShortcut(
    order: List<String>,
    visibleKeys: Set<String>,
    source: String,
    target: String
): List<String> {
    val visible = order.filter(visibleKeys::contains).toMutableList()
    val from = visible.indexOf(source)
    val to = visible.indexOf(target)
    if (from < 0 || to < 0 || from == to) return order

    visible.add(to, visible.removeAt(from))
    val updated = visible.iterator()
    return order.map { if (it in visibleKeys) updated.next() else it }
}
