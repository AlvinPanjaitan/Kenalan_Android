package com.kenalan.app.domain.model

import android.net.Uri

data class AvatarPreset(
    val id: String,
    val url: String
)

object AvatarPresets {
    private const val BACKGROUNDS = "ddd6fe,fce7f3,d1fae5,fef3c7,bfdbfe"

    private fun dicebearUrl(style: String, seed: String): String {
        val encoded = Uri.encode(seed)
        return "https://api.dicebear.com/9.x/$style/svg?seed=$encoded&backgroundColor=$BACKGROUNDS&radius=50"
    }

    val presets: List<AvatarPreset> = listOf(
        AvatarPreset("notionists-1", dicebearUrl("notionists-neutral", "Kenalan Mint")),
        AvatarPreset("notionists-2", dicebearUrl("notionists-neutral", "Kenalan Coral")),
        AvatarPreset("notionists-3", dicebearUrl("notionists-neutral", "Kenalan Sage")),
        AvatarPreset("adventurer-1", dicebearUrl("adventurer-neutral", "Kenalan Nova")),
        AvatarPreset("adventurer-2", dicebearUrl("adventurer-neutral", "Kenalan Pixel")),
        AvatarPreset("adventurer-3", dicebearUrl("adventurer-neutral", "Kenalan Dawn")),
        AvatarPreset("lorelei-1", dicebearUrl("lorelei-neutral", "Kenalan Bloom")),
        AvatarPreset("lorelei-2", dicebearUrl("lorelei-neutral", "Kenalan Luna")),
        AvatarPreset("bottts-1", dicebearUrl("bottts-neutral", "Kenalan Robo")),
        AvatarPreset("bottts-2", dicebearUrl("bottts-neutral", "Kenalan Byte")),
        AvatarPreset("fun-emoji-1", dicebearUrl("fun-emoji", "Kenalan Spark")),
        AvatarPreset("fun-emoji-2", dicebearUrl("fun-emoji", "Kenalan Joy"))
    )

    fun defaultFor(seed: String): String {
        if (seed.isEmpty()) return presets.first().url
        var hash = 0U
        for (ch in seed) {
            hash = hash * 31U + ch.code.toUInt()
        }
        val index = (hash % presets.size.toUInt()).toInt()
        return presets[index].url
    }

    fun random(): String = presets.random().url
}
