package com.mrboomdev.awery.extension.bundled.anilist

/**
 * @throws IllegalArgumentException If unable to serialize any value
 */
private fun String.toGraphqlString() = buildString {
    append('"')
    for(character in this@toGraphqlString) {
        when(character) {
            '\\' -> append("\\\\")
            '"' -> append("\\\"")
            '\n' -> append("\\n")
            '\r' -> append("\\r")
            '\t' -> append("\\t")
            else -> append(character)
        }
    }
    append('"')
}

fun graphqlParams(
    vararg params: Pair<String, Any?>
) = params.toList()
    .filter { it.second != null }
    .joinToString(", ") { (key, value) -> 
        val formattedValue = when(value) {
            is Number, is Boolean -> value.toString()
            is Enum<*> -> value.name
            is String -> value.toGraphqlString()
            else -> throw IllegalArgumentException("${value?.let { it::class.qualifiedName }}")
        }
        
        "$key: $formattedValue"
    }