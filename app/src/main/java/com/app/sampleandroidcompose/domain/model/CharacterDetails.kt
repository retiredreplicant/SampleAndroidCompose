package com.app.sampleandroidcompose.domain.model

data class CharacterDetails(
    val id: Int,
    val name: String? = null,
    val realName: String? = null,
    val deck: String? = null,
    val imageUrl: String? = null,
    val issueAppearances: Int? = null,
    val powers: List<String> = emptyList()
)
