package com.iaso.app.core.designsystem

import androidx.compose.ui.graphics.Color

// Official IASO Botanical Swiss Palette (synced with iaso-brand-assets)
val IasoBotanicalGreen = Color(0xFF24483C)
val IasoDarkForest = Color(0xFF192D26)
val IasoWarmAmber = Color(0xFFD49B70)
val IasoWarmIvory = Color(0xFFF6F4EE)

// Light Theme Surfaces & Accents
val IasoBackgroundLight = IasoWarmIvory
val IasoSurfaceLight = Color(0xFFFFFFFF)
val IasoSurfaceVariantLight = Color(0xFFECE9E0)
val IasoHairlineLight = Color(0xFFE1DDD2)

val IasoPrimaryLight = IasoBotanicalGreen
val IasoOnPrimaryLight = IasoWarmIvory
val IasoPrimaryContainerLight = Color(0xFFDCE9E3)
val IasoOnPrimaryContainerLight = IasoDarkForest

val IasoSecondaryLight = Color(0xFF4B6259)
val IasoOnSecondaryLight = Color(0xFFFFFFFF)
val IasoSecondaryContainerLight = Color(0xFFE7EDE9)
val IasoOnSecondaryContainerLight = IasoDarkForest

val IasoTextPrimaryLight = IasoDarkForest
val IasoTextSecondaryLight = Color(0xFF54635C)

// Botanical Dark Theme Surfaces & Accents
val IasoBackgroundDark = Color(0xFF0E1613)
val IasoSurfaceDark = Color(0xFF16221D)
val IasoSurfaceVariantDark = Color(0xFF20302A)
val IasoHairlineDark = Color(0xFF2B3E37)

val IasoPrimaryDark = Color(0xFF72C5A5)
val IasoOnPrimaryDark = Color(0xFF0D261D)
val IasoPrimaryContainerDark = IasoBotanicalGreen
val IasoOnPrimaryContainerDark = IasoWarmIvory

val IasoSecondaryDark = IasoWarmAmber
val IasoOnSecondaryDark = Color(0xFF28190B)
val IasoSecondaryContainerDark = Color(0xFF3A2A1C)
val IasoOnSecondaryContainerDark = Color(0xFFF8E6D6)

val IasoTextPrimaryDark = IasoWarmIvory
val IasoTextSecondaryDark = Color(0xFFA8B8B0)

// Clinical Semantic Status Tokens (Light + Dark pairs)
val StatusTakenBgLight = Color(0xFFDDEEE4)
val StatusTakenFgLight = IasoBotanicalGreen
val StatusTakenBgDark = Color(0xFF18392B)
val StatusTakenFgDark = Color(0xFF7BE0B6)

val StatusDueBgLight = Color(0xFFDDECF4)
val StatusDueFgLight = Color(0xFF154E6B)
val StatusDueBgDark = Color(0xFF162F3D)
val StatusDueFgDark = Color(0xFF7ACAF7)

val StatusOverdueBgLight = Color(0xFFFBEAE6)
val StatusOverdueFgLight = Color(0xFFB3261E)
val StatusOverdueBgDark = Color(0xFF3E1818)
val StatusOverdueFgDark = Color(0xFFF4958E)

val StatusSnoozedBgLight = Color(0xFFFAF0E3)
val StatusSnoozedFgLight = Color(0xFF8C5320)
val StatusSnoozedBgDark = Color(0xFF3B2817)
val StatusSnoozedFgDark = IasoWarmAmber

val StatusSkippedBgLight = Color(0xFFEBE8DF)
val StatusSkippedFgLight = Color(0xFF555E5A)
val StatusSkippedBgDark = Color(0xFF222D28)
val StatusSkippedFgDark = Color(0xFFAAB8B2)

val StatusWarningLight = Color(0xFFA05B24)
val StatusWarningDark = IasoWarmAmber
val StatusErrorLight = Color(0xFFBA1A1A)
val StatusErrorDark = Color(0xFFFF897D)
