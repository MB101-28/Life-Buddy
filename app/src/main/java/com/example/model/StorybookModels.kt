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

val STORYBOOK_PAGE_COUNT_OPTIONS = listOf(12, 15, 20, 24, 30)

data class PrebuiltPaintedBookSpec(
    val id: String,
    val title: String,
    val ideaPrompt: String,
    val artStyle: StorybookArtStyle,
    val drawableResId: Int,
    val pagesText: List<Pair<String, String>>
)

val prebuiltPaintedBookSpecs: List<PrebuiltPaintedBookSpec> = listOf(
    PrebuiltPaintedBookSpec(
        id = "prebuilt_starlight_meadow",
        title = "The Starlight Meadow Mystery",
        ideaPrompt = "A gentle lantern adventure across glowing chamomile hills with sparkling dewdrops.",
        artStyle = StorybookArtStyle.WATERCOLOR,
        drawableResId = com.example.R.drawable.img_book_starlight_meadow_1796286503172,
        pagesText = listOf(
            "When dusk painted the valley lavender, [CHILD] and [MASCOT] tied two tiny golden bells to their lantern." to "Painted golden lantern glowing over soft lavender hills at twilight",
            "Right by the mossy bridge, a trail of silver dewdrops twinkled like tiny fallen stars." to "Sparkling dewdrop trail across a cozy mossy wooden bridge",
            "Before taking a single step, [CHILD] sipped cool water from the clover canteen so both adventurers felt wide awake." to "Child and cute animal buddy sipping fresh water beside wildflowers",
            "Behind the tall ferns sat three sleepy hedgehogs trying to count fireflies before bedtime." to "Three friendly hedgehogs watching fireflies swirl above fern leaves",
            "\"Hold our lantern beam high!\" whispered [MASCOT], gently guiding each firefly back toward the willow tree." to "Warm lantern light illuminating dancing fireflies near a willow",
            "At the top of Moonbeam Hill, the night breeze smelled like chamomile tea and pine needles." to "Cozy hilltop overlooking moonlit chamomile meadow",
            "Suddenly, a soft humming sound drifted from inside a hollow oak curled with ivy." to "Ancient hollow oak tree wrapped in gentle glowing ivy",
            "Inside wasn't a scary creature at all — just a tiny cricket orchestra tuning leaf violins!" to "Tiny crickets playing leaf violins inside a warm lit tree hollow",
            "[CHILD] and [MASCOT] stretched their arms like tall branches and swayed to the lullaby." to "Child and mascot stretching happily under twinkling stars",
            "The cricket conductor bowed low and gifted them a golden clover badge for kindness and steady habits." to "Glowing golden clover badge resting on soft moss",
            "Walking back home beneath the crescent moon, every yawn felt softer than cotton clouds." to "Crescent moon floating above quiet cottage and cozy path",
            "Tucked beneath warm quilts, [CHILD] and [MASCOT] whispered thank you to the starlight meadow and drifted to sleep." to "Cozy bedroom window looking out at peaceful starlight meadow"
        )
    ),
    PrebuiltPaintedBookSpec(
        id = "prebuilt_forest_picnic",
        title = "The Sunny Forest Picnic",
        ideaPrompt = "A bright woodland afternoon filled with fruit snacks, water waterfalls, and treehouse friends.",
        artStyle = StorybookArtStyle.CRAYON_DREAM,
        drawableResId = com.example.R.drawable.img_book_forest_picnic_1796286503871,
        pagesText = listOf(
            "Morning sunlight peeked through maple leaves as [CHILD] and [MASCOT] packed a red checkered picnic basket." to "Sunlit maple forest glade with checkered picnic basket",
            "First inside went crisp apple slices, crunchy carrots, and two sparkling water bottles." to "Fresh fruit snacks and shiny water bottles on a blanket",
            "Down the pinecone path, a blue jay hopped along singing, \"Who's ready for stretching games?\"" to "Cheerful blue jay perched above a mossy pinecone trail",
            "At Whispering Brook, [MASCOT] led ten happy frog jumps from one smooth stepping stone to another." to "Cute mascot doing cheerful jumps across smooth stream stones",
            "After all that leaping, [CHILD] poured cool water for everyone — even a thirsty little squirrel!" to "Sharing fresh drinking water with friendly squirrel by brook",
            "Up in the oak treehouse, bunny bakers had arranged berry muffins in neat sunny rows." to "Cozy wooden treehouse bakery filled with warm berry muffins",
            "Before snacking, every woodland friend remembered to wash paws and hands until they sparkled." to "Forest friends washing hands at a bubbling acorn basin",
            "A sudden gust lifted [MASCOT]'s sun hat straight onto the lowest cedar branch!" to "Playful breeze lifting a straw sun hat toward low branch",
            "Working together with a long birch twig and big teamwork cheers, [CHILD] rescued the hat in seconds." to "Child and mascot celebrating rescuing a straw sun hat",
            "Everyone shared laughs and crunchy melon stars while golden butterflies floated past." to "Picnic blanket surrounded by golden butterflies in dappled sun",
            "As afternoon shadows grew long, [CHILD] tidied the basket cleanly without leaving a single crumb." to "Neat woven basket packed beside clean meadow grass",
            "Walking home hand-in-paw, both buddies cheered for fresh air, strong muscles, and sunny kindness." to "Warm sunset footpath leading toward cozy village home"
        )
    ),
    PrebuiltPaintedBookSpec(
        id = "prebuilt_ocean_bubble",
        title = "The Ocean Bubble Train",
        ideaPrompt = "Riding a pearl submarine bubble train beneath pastel coral reefs to greet sea turtles.",
        artStyle = StorybookArtStyle.CLAY_3D,
        drawableResId = com.example.R.drawable.img_book_ocean_bubble_1796286504277,
        pagesText = listOf(
            "Beside the pastel harbor, a pearly bubble train chimed softly beneath gentle turquoise waves." to "Pastel pearl bubble submarine train glowing beneath turquoise sea",
            "Conductor Starfish tipped his sailor cap and welcomed [CHILD] and [MASCOT] into Car Number Three." to "Friendly starfish conductor waving beside cozy sea cabin",
            "Through round glass portholes, neon-peach coral gardens swayed like underwater ribbons." to "Soft peach and mint coral reef visible through porthole window",
            "\"Hydration station ahead!\" announced the speaker, serving frosty kelp-mint spring water in shell cups." to "Sea shell cups filled with sparkling fresh water onboard",
            "At Seahorse Switchyard, five baby sea turtles climbed aboard wearing tiny lavender backpacks." to "Baby sea turtles with pastel backpacks boarding bubble train",
            "When the bubble engine slowed near a kelp forest, everyone did seated shoulder rolls together." to "Passengers doing gentle arm and shoulder stretches inside train",
            "A giant pearl clam yawned open to reveal shimmering sand-dollar postcards for faraway reefs." to "Smiling giant pearl clam holding bright sea postcards",
            "[MASCOT] helped stamp each postcard with a tidy sea-otter seal so none would float astray." to "Mascot stamping cozy sea postcards at wooden conductor desk",
            "Passing through the Rainbow Jellyfish Tunnel, soft blue bells played a peaceful five-note song." to "Bioluminescent pastel jellyfish lighting an underwater tunnel",
            "At Sleepy Lagoon Terminal, the turtle family waved goodnight from sandy coral pillows." to "Sleepy sea turtles waving from cozy sandy coral beds",
            "The bubble train rose back toward moonlight ripples, leaving trails of silver fizz." to "Pearl train ascending gently toward calm moonlit ocean surface",
            "Back on the cozy pier, [CHILD] and [MASCOT] tucked their shell tickets beside the bed and smiled." to "Shell train tickets resting on wooden nightstand at bedtime"
        )
    ),
    PrebuiltPaintedBookSpec(
        id = "prebuilt_dragon_stretch",
        title = "Barnaby the Cloud Dragon's Stretch",
        ideaPrompt = "Teaching a sleepy baby cloud dragon bedtime stretches, tooth brushing, and cozy breathing.",
        artStyle = StorybookArtStyle.STARLIGHT_GOUACHE,
        drawableResId = com.example.R.drawable.img_book_dragon_stretch_1796286504831,
        pagesText = listOf(
            "High above marshmallow rooftops lived Barnaby, a pudgy baby dragon made of fluffy silver clouds." to "Fluffy pastel cloud dragon curled atop cozy twilight clouds",
            "Barnaby loved flying loops all afternoon, which sometimes left his wings tangled and wiggly." to "Baby cloud dragon playfully tumbling through sunset puffs",
            "Tonight [CHILD] and [MASCOT] floated up on a star-pillow glider to share their calm bedtime plan." to "Child and mascot gliding on a glowing star pillow through dusk",
            "Step one was a cool glass of moon-spring water to soothe Barnaby's smoky little throat." to "Offering cool clear glass of water to friendly cloud dragon",
            "Next came the Sky Reach Stretch — lifting wings wide, breathing in slowly for four cozy counts." to "Cloud dragon and mascot doing wide wing stretches together",
            "Barnaby giggled as his fluffy tail uncurled in slow gentle circles like floating cotton candy." to "Smiling baby dragon swirling a cottony pastel cloud tail",
            "Then it was brush-time! With minty cloud-foam toothpaste, Barnaby polished every pearl tooth clean." to "Dragon brushing sparkling clean teeth beside a star mirror",
            "Out came the quiet chime bell — screens and sparklers tucked neatly away in the cedar chest." to "Wooden chest closing gently as cozy night lamp warms room",
            "Together they arranged three fluffy cloud cushions facing the northern constellations." to "Three plump pastel pillows arranged beneath starry night sky",
            "[MASCOT] hummed a three-breath lullaby: breathe in courage, breathe out worries, rest soft." to "Mascot humming calmly while stars twinkle over dark indigo sky",
            "Barnaby's eyelids fluttered shut, releasing one tiny puff of warm cinnamon-scented steam." to "Sleepy cloud dragon curled happily with peaceful closed eyes",
            "Tucked safely below, [CHILD] and [MASCOT] closed their eyes too — ready for tomorrow's bright healthy start." to "Peaceful sleeping child and mascot under starry quilt"
        )
    )
)

