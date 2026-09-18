package com.coban.app.domain.model

data class Thought(
    val id: Long = 0,
    val text: String,
    val isBuiltIn: Boolean,
    val category: ThoughtCategory = ThoughtCategory.OTHER
)
