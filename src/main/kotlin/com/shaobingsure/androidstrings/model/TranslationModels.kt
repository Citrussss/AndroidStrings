package com.shaobingsure.androidstrings.model

data class TranslationRow(
    val type: ResourceType,
    val name: String,
    val key: String? = null,
    val translatable: Boolean? = null,
    val valuesByLocale: Map<String, String>,
)

data class LocaleStringsFile(
    val locale: String,
    val entries: List<StringResourceEntry>,
)
