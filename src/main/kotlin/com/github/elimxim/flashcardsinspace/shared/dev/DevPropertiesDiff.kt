package com.github.elimxim.flashcardsinspace.shared.dev

import tools.jackson.databind.JsonNode
import tools.jackson.databind.PropertyNamingStrategies
import tools.jackson.databind.json.JsonMapper

private val mapper = JsonMapper.builder()
    .propertyNamingStrategy(PropertyNamingStrategies.KEBAB_CASE)
    .build()

fun DevProperties.diffTo(other: DevProperties): List<String> {
    val before = flatten(mapper.valueToTree(this))
    val after = flatten(mapper.valueToTree(other))
    return (before.keys + after.keys)
        .filter { before[it] != after[it] }
        .map { "$it: ${before[it] ?: "none"} -> ${after[it] ?: "none"}" }
}

private fun flatten(node: JsonNode, path: String = ""): Map<String, String> = when {
    node.isNull -> emptyMap()
    node.isObject -> node.properties().map { (name, value) ->
        flatten(value, if (path.isEmpty()) name else "$path.$name")
    }.merge()
    node.isArray -> node.values().mapIndexed { index, item ->
        flatten(item, "$path[${item.get("name")?.asString() ?: index}]")
    }.merge()
    else -> mapOf(path to node.asString())
}

private fun List<Map<String, String>>.merge() = fold(emptyMap<String, String>()) { all, next -> all + next }
