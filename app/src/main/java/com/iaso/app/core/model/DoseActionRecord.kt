package com.iaso.app.core.model

import java.time.Instant

data class DoseActionRecord(
    val id: String,
    val doseInstanceId: String,
    val medicineId: String,
    val previousState: DoseState?,
    val newState: DoseState,
    val actionTime: Instant = Instant.now(),
    val source: ActionSource,
    val note: String? = null,
    val correctionReason: String? = null,
    val isCorrection: Boolean = false
)
