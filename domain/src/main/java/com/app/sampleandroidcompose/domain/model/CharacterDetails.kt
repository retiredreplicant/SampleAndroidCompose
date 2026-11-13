package com.app.sampleandroidcompose.domain.model

/**
 * Domain model for the details screen (see CharacterSummary for the list screen's model).
 *
 * `data class`: Kotlin generates equals/hashCode (compare by values, not identity), toString and
 * copy(). Value equality matters for StateFlow, which skips emitting a value equal to the last.
 *
 * Most fields are nullable because Comic Vine may omit them; the UI decides what to show instead.
 * Default values let tests and previews set only the fields they care about.
 */
data class CharacterDetails(
    val id: Int,
    val name: String? = null,
    val realName: String? = null,
    val deck: String? = null,
    val imageUrl: String? = null,
    val issueAppearances: Int? = null,
    val powers: List<String> = emptyList()
)
