package dev.jdgarita.frnk.review.impl.ext

/** The first element that matches [isPreferred], else the first element, else `null`. */
internal fun <T> List<T>.preferring(isPreferred: (T) -> Boolean): T? = firstOrNull(isPreferred) ?: firstOrNull()