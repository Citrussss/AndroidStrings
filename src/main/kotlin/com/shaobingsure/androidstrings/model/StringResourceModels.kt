package com.shaobingsure.androidstrings.model

data class StringResourceEntry(
    val type: ResourceType,
    val name: String,
    val key: String? = null,
    val value: String,
    val translatable: Boolean? = null,
)

enum class ResourceType {
    STRING,
    PLURALS,
    STRING_ARRAY,
}
