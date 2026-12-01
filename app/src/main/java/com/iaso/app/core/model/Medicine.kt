package com.iaso.app.core.model

import java.time.Instant
import java.time.LocalDate

enum class MedicineCategory(val displayName: String) {
    TABLET("Tablet"),
    CAPSULE("Capsule"),
    LIQUID("Liquid"),
    INJECTION("Injection"),
    INHALER("Inhaler"),
    DROPS("Drops"),
    TOPICAL("Topical / Cream"),
    PATCH("Patch"),
    POWDER("Powder"),
    OTHER("Other")
}

enum class MedicineStatus {
    ACTIVE,
    PAUSED,
    COMPLETED,
    ARCHIVED
}

data class Medicine(
    val id: String,
    val name: String,
    val genericName: String? = null,
    val category: MedicineCategory = MedicineCategory.TABLET,
    val strength: String? = null,
    val dosageFormAndRoute: String? = null,
    val defaultDoseAmount: Double = 1.0,
    val doseUnit: String = "tablet",
    val instructions: String? = null,
    val status: MedicineStatus = MedicineStatus.ACTIVE,
    val colorHex: String? = null,
    val prescribingClinician: String? = null,
    val pharmacy: String? = null,
    val prescriptionDate: LocalDate? = null,
    val notes: String? = null,
    val createdAt: Instant = Instant.now(),
    val updatedAt: Instant = Instant.now()
)
