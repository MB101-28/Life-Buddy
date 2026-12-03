package com.example.model

enum class StorybookArtStyle(
    val id: String,
    val label: String,
    val emoji: String,
    val promptHint: String
) {
    WATERCOLOR(
        id = "watercolor",
        label = "Soft Watercolor",
        emoji = "🎨",
        promptHint = "soft warm children's picture-book watercolor painting, gentle brush texture, cozy pastel colors"
    ),
    CLAY_3D(
        id = "clay_3d",
        label = "Cozy 3D Toy",
        emoji = "🧸",
        promptHint = "cute tactile 3D storybook clay and felt miniature art, soft rounded shapes, warm sunlit studio"
    ),
    CRAYON_DREAM(
        id = "crayon",
        label = "Crayon Sketch",
        emoji = "🖍️",
        promptHint = "cheerful hand-drawn colored pencil and wax crayon children's book illustration on warm cream paper"
    ),
    STARLIGHT_GOUACHE(
        id = "starlight",
        label = "Dreamy Pastel",
        emoji = "🌙",
        promptHint = "dreamy bedtime gouache picture-book art, glowing stars, soft lavender and golden lantern light"
    );

    companion object {
        fun fromId(raw: String?): StorybookArtStyle =
            entries.firstOrNull { it.id == raw || it.name == raw } ?: WATERCOLOR
    }
}

enum class StorybookPageStatus {
    PENDING,
    GENERATING,
    READY,
    FAILED;

    companion object {
        fun fromRaw(raw: String?): StorybookPageStatus =
            entries.firstOrNull { it.name == raw } ?: PENDING
    }
}

data class StorybookPage(
    val pageNumber: Int,
    val narrationText: String,
    val illustrationPrompt: String,
    val localImagePath: String = "",
    val status: StorybookPageStatus = StorybookPageStatus.PENDING,
    val errorNote: String = ""
)

data class GeneratedStorybook(
    val id: String,
    val title: String,
    val ideaPrompt: String,
    val artStyle: StorybookArtStyle = StorybookArtStyle.WATERCOLOR,
    val targetPageCount: Int = 10,
    val childName: String = "Buddy",
    val mascotName: String = "Sprout",
    val createdAtMillis: Long = System.currentTimeMillis(),
    val pages: List<StorybookPage> = emptyList()
) {
    val readyIllustrationsCount: Int
        get() = pages.count { it.status == StorybookPageStatus.READY && it.localImagePath.isNotBlank() }

    val hasPendingOrFailedIllustrations: Boolean
        get() = pages.any { it.status != StorybookPageStatus.READY || it.localImagePath.isBlank() }

    val coverImagePath: String
        get() = pages.firstOrNull { it.localImagePath.isNotBlank() }?.localImagePath.orEmpty()

    fun toBedtimeStory(): BedtimeStory {
        val safeParagraphs = pages.map { page ->
            "Page ${page.pageNumber}: ${page.narrationText}"
        }.ifEmpty { listOf("Once upon a time, $childName and $mascotName had a cozy adventure.") }
        return BedtimeStory(
            id = "ai_book_$id",
            title = title,
            emoji = artStyle.emoji,
            durationHint = "${pages.size} pages • Offline",
            paragraphs = safeParagraphs
        )
    }
}

data class StorybookIdeaStarter(
    val title: String,
    val emoji: String,
    val prompt: String
)

val storybookIdeaStarters: List<StorybookIdeaStarter> = listOf(
    StorybookIdeaStarter(
        title = "Space Pajama Picnic",
        emoji = "🚀",
        prompt = "A cozy adventure where my mascot and I pack water bottles and fly a rainbow pillow rocket to picnic on a friendly marshmallow moon."
    ),
    StorybookIdeaStarter(
        title = "Secret Waterfalls",
        emoji = "💧",
        prompt = "Exploring an enchanted mint-green forest where sparkling raindrops teach tiny woodland animals how to stay hydrated and strong."
    ),
    StorybookIdeaStarter(
        title = "Sleepy Cloud Dragon",
        emoji = "🐉",
        prompt = "Helping a gentle baby cloud dragon finish stretching, brushing teeth, and finding the coziest starlight blanket before bedtime."
    ),
    StorybookIdeaStarter(
        title = "Treehouse Bakery",
        emoji = "🧁",
        prompt = "Opening a sunny treehouse fruit-and-water cafe for forest friends with funny stretching dances between every order."
    ),
    StorybookIdeaStarter(
        title = "Ocean Bubble Train",
        emoji = "🐳",
        prompt = "Riding a glowing submarine bubble train under the pastel sea to deliver happy bedtime wishes to sleepy sea turtles."
    )
)

val STORYBOOK_PAGE_COUNT_OPTIONS = listOf(10, 12, 15, 20)
