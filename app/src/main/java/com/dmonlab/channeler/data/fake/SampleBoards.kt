package com.dmonlab.channeler.data.fake

import com.dmonlab.channeler.data.model.Board

/**
 * Realistic sample boards used as an offline/first-launch fallback before
 * `/boards.json` arrives (or when it cannot be reached). Live network boards replace
 * these while preserving pin state in the network-backed repository.
 */
object SampleBoards {
    val boards: List<Board> = listOf(
        Board(
            code = "g",
            name = "Technology",
            category = "Technology",
            isNsfw = false,
            description = "Hardware, software, programming and general tech discussion.",
            isPinned = true,
        ),
        Board(
            code = "vg",
            name = "Video Games",
            category = "Video Games",
            isNsfw = false,
            description = "News, reviews, screenshots and discussion for every platform.",
            isPinned = true,
        ),
        Board(
            code = "v",
            name = "Video Games",
            category = "Video Games",
            isNsfw = false,
            description = "Video games, industry culture and general gaming talk.",
        ),
        Board(
            code = "a",
            name = "Anime & Manga",
            category = "Anime & Manga",
            isNsfw = false,
            description = "Anime, manga, light novels and related media discussion.",
            isPinned = true,
        ),
        Board(
            code = "m",
            name = "Mecha",
            category = "Anime & Manga",
            isNsfw = false,
            description = "Robots, mecha anime, model kits and related topics.",
        ),
        Board(
            code = "tg",
            name = "Traditional Games",
            category = "Games",
            isNsfw = false,
            description = "Tabletop RPGs, board games, card games and wargames.",
        ),
        Board(
            code = "ck",
            name = "Food & Cooking",
            category = "Interests",
            isNsfw = false,
            description = "Recipes, cooking techniques and everything food-related.",
        ),
        Board(
            code = "fit",
            name = "Fitness",
            category = "Interests",
            isNsfw = false,
            description = "Workout routines, nutrition and fitness progress discussion.",
        ),
        Board(
            code = "sci",
            name = "Science & Math",
            category = "Science",
            isNsfw = false,
            description = "Physics, mathematics, engineering and the natural sciences.",
        ),
        Board(
            code = "lit",
            name = "Literature",
            category = "Creative",
            isNsfw = false,
            description = "Books, poetry, writing critique and literary discussion.",
        ),
        Board(
            code = "mu",
            name = "Music",
            category = "Creative",
            isNsfw = false,
            description = "Genres, instruments, production and music sharing.",
        ),
        Board(
            code = "fa",
            name = "Fashion",
            category = "Creative",
            isNsfw = false,
            description = "Style, clothing, aesthetics and fashion critique.",
        ),
        Board(
            code = "p",
            name = "Photography",
            category = "Creative",
            isNsfw = false,
            description = "Cameras, technique, critique and photo threads.",
        ),
        Board(
            code = "b",
            name = "Random",
            category = "Miscellaneous",
            isNsfw = true,
            description = "Unfiltered random discussion with no fixed topic.",
        ),
        Board(
            code = "pol",
            name = "Politically Incorrect",
            category = "Miscellaneous",
            isNsfw = true,
            description = "Politics and current events discussion. NSFW content possible.",
        ),
        Board(
            code = "s",
            name = "Sexy Beautiful Women",
            category = "Adult",
            isNsfw = true,
            description = "Adult photo threads for consenting adults only.",
        ),
        Board(
            code = "gif",
            name = "Adult GIF",
            category = "Adult",
            isNsfw = true,
            description = "Adult animated GIFs and webms. NSFW.",
        ),
        Board(
            code = "hm",
            name = "Hentai",
            category = "Adult",
            isNsfw = true,
            description = "Adult anime and manga content. NSFW.",
        ),
        Board(
            code = "e",
            name = "Ecchi",
            category = "Adult",
            isNsfw = true,
            description = "Suggestive anime and manga imagery. NSFW.",
        ),
        Board(
            code = "d",
            name = "Adult Cartoons",
            category = "Adult",
            isNsfw = true,
            description = "Adult-oriented cartoons and illustrations. NSFW.",
        ),
    )
}
