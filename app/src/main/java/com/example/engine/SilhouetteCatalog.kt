package com.example.engine

/**
 * Handcrafted binary silhouette masks for milestone levels and the Living Silhouette Gallery.
 */
data class SilhouetteMilestone(
    val id: String,
    val title: String,
    val subtitle: String,
    val milestoneLevel: Int,
    val rows: Int,
    val cols: Int,
    val activeMask: List<List<Boolean>>
)

object SilhouetteCatalog {

    val milestones: List<SilhouetteMilestone> = listOf(
        createMilestone(
            id = "crimson_heart",
            title = "Crimson Heart",
            subtitle = "Warmth in closed symmetry",
            milestoneLevel = 2,
            pattern = "0110110/1111111/1111111/0111110/0011100/0001000"
        ),
        createMilestone(
            id = "meditating_focus",
            title = "Meditating Focus",
            subtitle = "Stillness along the center line",
            milestoneLevel = 4,
            pattern = "001100/001100/101101/111111/001100/011110/111111"
        ),
        createMilestone(
            id = "blooming_lotus",
            title = "Blooming Lotus",
            subtitle = "Petals unfolding in harmony",
            milestoneLevel = 6,
            pattern = "0001000/0011100/0111110/1111111/0111110/0011100"
        ),
        createMilestone(
            id = "sky_lantern",
            title = "Sky Lantern",
            subtitle = "A quiet ember rising at dusk",
            milestoneLevel = 8,
            pattern = "001100/011110/111111/111111/011110/001100/001100"
        ),
        createMilestone(
            id = "starlight_crown",
            title = "Starlight Crown",
            subtitle = "Radiant peaks in balance",
            milestoneLevel = 10,
            pattern = "1001001/1101011/1111111/0111110/0111110"
        ),
        createMilestone(
            id = "lunar_ring",
            title = "Lunar Eclipse",
            subtitle = "A quiet halo around open space",
            milestoneLevel = 12,
            pattern = "0011100/0111110/1100011/1100011/1100011/0111110/0011100"
        ),
        createMilestone(
            id = "monarch_butterfly",
            title = "Monarch Wings",
            subtitle = "Mirrored flight in effortless rhythm",
            milestoneLevel = 14,
            pattern = "1100011/1110111/0111110/0111110/1110111/1100011"
        ),
        createMilestone(
            id = "sacred_diamond",
            title = "Sacred Prism",
            subtitle = "Faceted light folded around stillness",
            milestoneLevel = 16,
            pattern = "0001000/0011100/0111110/1110111/0111110/0011100/0001000"
        ),
        createMilestone(
            id = "hourglass_flow",
            title = "Hourglass Flow",
            subtitle = "Unrushed sand suspended in light",
            milestoneLevel = 18,
            pattern = "111111/011110/001100/001100/001100/011110/111111"
        ),
        createMilestone(
            id = "solar_phoenix",
            title = "Solar Phoenix",
            subtitle = "Rising radiance across seven arcs",
            milestoneLevel = 20,
            pattern = "0001000/1011101/1111111/0111110/0011100/0110110/1100011"
        )
    )

    fun byId(id: String): SilhouetteMilestone? = milestones.firstOrNull { it.id == id }

    /**
     * Returns the silhouette milestone assigned to [levelNumber] in Connect Mode, or null for
     * procedural mandala levels.
     *
     * Even levels 2..20 host the 10 handcrafted milestones; levels 25, 30, 35, ...
     * cycle through the full 10-silhouette collection every 5 levels with fresh inner circuits.
     */
    fun forLevel(levelNumber: Int, mode: GameMode): SilhouetteMilestone? {
        if (mode != GameMode.CONNECT) return null
        milestones.firstOrNull { it.milestoneLevel == levelNumber }?.let { return it }
        if (levelNumber >= 25 && levelNumber % 5 == 0) {
            val cycleIndex = ((levelNumber / 5) - 5) % milestones.size
            return milestones[cycleIndex]
        }
        return null
    }

    /**
     * Picks a deterministic daily silhouette for a given date key (YYYYMMDD).
     */
    fun forDailySeed(dateKey: Int): SilhouetteMilestone {
        val idx = ((dateKey % milestones.size) + milestones.size) % milestones.size
        return milestones[idx]
    }

    private fun createMilestone(
        id: String,
        title: String,
        subtitle: String,
        milestoneLevel: Int,
        pattern: String
    ): SilhouetteMilestone {
        val rowStrings = pattern.split("/")
        val rows = rowStrings.size
        val cols = rowStrings.first().length
        val mask = rowStrings.map { rowStr ->
            require(rowStr.length == cols) { "Silhouette $id has inconsistent row width" }
            rowStr.map { ch -> ch == '1' }
        }
        return SilhouetteMilestone(
            id = id,
            title = title,
            subtitle = subtitle,
            milestoneLevel = milestoneLevel,
            rows = rows,
            cols = cols,
            activeMask = mask
        )
    }
}
