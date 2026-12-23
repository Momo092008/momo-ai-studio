package com.example.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

// Momo AI Studio — Velvet Sakura Pink & Purple Palette

// Brand Accents
val SakuraPink = Color(0xFFFF5CA8)
val SakuraPinkLight = Color(0xFFFF9ACA)
val SakuraPinkDeep = Color(0xFFD81B7A)
val ElectricViolet = Color(0xFFB57BFF)
val ElectricVioletLight = Color(0xFFD7B8FF)
val RoyalAmethyst = Color(0xFF7B2CBF)
val RoseGoldSparkle = Color(0xFFFFC2DC)
val BerryGlow = Color(0xFF6B1246)
val PlumGlow = Color(0xFF43207A)
val MintSuccess = Color(0xFF6EE7B7)
val AmberNotice = Color(0xFFFCD34D)
val CoralError = Color(0xFFFF6B8A)

// Dark Studio Surfaces (Default)
val StudioDarkBackground = Color(0xFF12071F)
val StudioDarkSurface = Color(0xFF180A29)
val StudioDarkSurfaceLow = Color(0xFF1E0E33)
val StudioDarkSurfaceMid = Color(0xFF281442)
val StudioDarkSurfaceHigh = Color(0xFF341B54)
val StudioDarkOutline = Color(0xFF56337D)
val StudioDarkOutlineVariant = Color(0xFF3A1F5A)
val StudioDarkOnSurface = Color(0xFFFCEEFF)
val StudioDarkOnSurfaceVariant = Color(0xFFCBB2E0)

// Light Blush Surfaces
val BlushLightBackground = Color(0xFFFFF4FA)
val BlushLightSurface = Color(0xFFFFF9FC)
val BlushLightSurfaceLow = Color(0xFFFCEEF6)
val BlushLightSurfaceMid = Color(0xFFF5E1F2)
val BlushLightSurfaceHigh = Color(0xFFEDD2EC)
val BlushLightOutline = Color(0xFFC8A0CC)
val BlushLightOutlineVariant = Color(0xFFE6CCE8)
val BlushLightOnSurface = Color(0xFF281038)
val BlushLightOnSurfaceVariant = Color(0xFF654175)

// Reusable Brand Gradients
object MomoGradients {
    val primaryButton = Brush.horizontalGradient(
        colors = listOf(Color(0xFFFF4D9D), Color(0xFFC054FF), Color(0xFF7E4BFF))
    )
    val pinkToViolet = Brush.linearGradient(
        colors = listOf(Color(0xFFFF5CA8), Color(0xFF9B5DE5))
    )
    val studioBannerOverlay = Brush.verticalGradient(
        colors = listOf(Color(0x3312071F), Color(0xB312071F), Color(0xF512071F))
    )
    val darkBackdrop = Brush.verticalGradient(
        colors = listOf(Color(0xFF210B38), Color(0xFF12071F), Color(0xFF190829))
    )
    val lightBackdrop = Brush.verticalGradient(
        colors = listOf(Color(0xFFFFE6F3), Color(0xFFFFF4FA), Color(0xFFF3E8FF))
    )
    val noticeCard = Brush.horizontalGradient(
        colors = listOf(Color(0xFF3B154A), Color(0xFF2B1654))
    )
}
