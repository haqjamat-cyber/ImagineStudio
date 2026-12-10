package com.imaginestudio.app.model

enum class EngineType(val label: String, val badge: String, val subtitle: String) {
    CLOUDFLARE("Cloudflare AI", "FAST", "FLUX.2 Klein • Daily Free"),
    KAGGLE("Kaggle GPU", "4K PRO", "Unlimited • Forge + Upscale")
}

data class StylePreset(
    val id: String,
    val label: String,
    val accentHex: Long,
    val suffix: String
)

data class AspectRatioPreset(
    val id: String,
    val label: String,
    val shortLabel: String,
    val width: Int,
    val height: Int,
    val boxW: Float,
    val boxH: Float
)

data class PromptIdea(
    val label: String,
    val prompt: String
)

data class AppSettings(
    val cloudflareWorkerUrl: String = "",
    val cloudflareAppSecret: String = "apna-secret-code-123",
    val kaggleTunnelUrl: String = "",
    val activeEngine: EngineType = EngineType.CLOUDFLARE,
    val isDarkTheme: Boolean = true
)

data class GeneratedImageItem(
    val id: String,
    val filePath: String,
    val prompt: String,
    val styleLabel: String,
    val width: Int,
    val height: Int,
    val seed: Long,
    val engine: EngineType,
    val timestamp: Long
)

object Presets {
    val styles = listOf(
        StylePreset("none", "Raw", 0xFFA1A1AA, ""),
        StylePreset(
            "3d_metallic",
            "3D Gold",
            0xFFE5B94E,
            "ultra-detailed 3D glossy metallic gold render, realistic studio reflections, dramatic rim lighting, sharp focus, 8k"
        ),
        StylePreset(
            "calligraphy",
            "Calligraphy",
            0xFFF59E0B,
            "ornate artistic Arabic and Urdu calligraphy composition, luxury gold foil embossed lettering on pure deep black background, museum studio lighting"
        ),
        StylePreset(
            "realistic",
            "Realistic",
            0xFF38BDF8,
            "photorealistic photography, natural cinematic lighting, 85mm lens, shallow depth of field, ultra sharp texture detail"
        ),
        StylePreset(
            "poster",
            "Poster Art",
            0xFFA78BFA,
            "professional graphic design poster layout, bold visual hierarchy, crisp framing, high contrast luxury print aesthetic"
        ),
        StylePreset(
            "minimal_logo",
            "Minimal Logo",
            0xFF34D399,
            "clean minimalist vector emblem logo design, geometric precision, balanced symmetry, solid clean background, luxury brand showcase"
        ),
        StylePreset(
            "cinematic",
            "Cinematic",
            0xFFFB7185,
            "cinematic film still, anamorphic lens bokeh, moody atmospheric color grading, rich shadows, masterpiece composition"
        ),
        StylePreset(
            "anime",
            "Anime Art",
            0xFF818CF8,
            "high-detail modern anime illustration, vibrant lighting, crisp clean lineart, atmospheric depth"
        )
    )

    val aspectRatios = listOf(
        AspectRatioPreset("1:1", "1:1 Square", "1:1", 1024, 1024, 16f, 16f),
        AspectRatioPreset("9:16", "9:16 Reels", "9:16", 768, 1344, 11f, 19f),
        AspectRatioPreset("16:9", "16:9 Wide", "16:9", 1344, 768, 20f, 12f),
        AspectRatioPreset("4:5", "4:5 Post", "4:5", 896, 1152, 14f, 17f),
        AspectRatioPreset("3:4", "3:4 Portrait", "3:4", 768, 1024, 13f, 18f),
        AspectRatioPreset("custom", "Custom", "Free", 1024, 1024, 16f, 16f)
    )

    val quickIdeas = listOf(
        PromptIdea(
            "Gold Calligraphy",
            "Luxury 3D metallic gold calligraphy emblem on pure matte black glass, dramatic rim lighting, razor sharp"
        ),
        PromptIdea(
            "Cinematic Mosque",
            "Grand Ottoman marble mosque courtyard at golden twilight, soft glowing lanterns, cinematic wide photography"
        ),
        PromptIdea(
            "Minimal Poster",
            "Modern geometric Islamic art poster frame with gold foil accents on deep obsidian background, studio print"
        ),
        PromptIdea(
            "3D Perfume",
            "Luxury oud perfume glass bottle on dark wet slate stone, warm amber studio lighting, 8k commercial product shot"
        )
    )
}
