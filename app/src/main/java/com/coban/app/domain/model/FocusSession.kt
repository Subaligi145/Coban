package com.coban.app.domain.model

import java.time.Instant

data class FocusSession(
    val id: Long = 0,
    val startTime: Instant,
    val plannedDurationMinutes: Int,
    val completed: Boolean,
    val brokenByPackage: String? = null,
    val isDeepFocus: Boolean = false
)
