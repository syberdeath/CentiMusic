package com.centikeys.keyboard

/**
 * Lightweight, offline word completion: the word being typed, then the most common words that
 * start with it. No learning and nothing leaves the device.
 */
object Suggestions {
    /** Common English words, most frequent first. */
    private val words: List<String> = (
        "the be to of and a in that have i it for not on with he as you do at this but his by from they we say her she " +
            "or an will my one all would there their what so up out if about who get which go me when make can like time no " +
            "just him know take people into year your good some could them see other than then now look only come its over " +
            "think also back after use two how our work first well way even new want because any these give day most us " +
            "is are was were been has had did does said made going really thanks thank please hello hey okay yes yeah " +
            "sorry love great nice sure maybe tomorrow today tonight morning night later soon right here where why what's " +
            "i'm don't can't it's that's you're i'll we're they're didn't doesn't isn't won't let's need home thing things " +
            "something nothing everything anything always never still again very much many more better best feel life " +
            "world long little before through down should call find tell ask work week weekend friend friends family " +
            "happy birthday meeting message keyboard design music song songs play playing listen phone remember around " +
            "another while last same different place every school talk start help show hear leave put mean keep house " +
            "together already almost enough beautiful awesome amazing wonderful definitely probably actually exactly " +
            "important interesting problem question answer number money pretty dinner lunch breakfast coffee water food " +
            "car city country game watch movie read book write picture photo send sent check plan ready free busy late " +
            "early minute minutes hour hours month months next open close stop wait walk run sleep eat drink buy pay " +
            "bring able away end hand head face name word words sound idea point fact case part group company system " +
            "program service story job night weather"
        ).split(" ").filter { it.isNotBlank() }.distinct()

    /** The trailing word in [textBeforeCursor] (letters and apostrophes), or "" after a space. */
    fun currentWord(textBeforeCursor: CharSequence?): String {
        if (textBeforeCursor.isNullOrEmpty()) return ""
        var i = textBeforeCursor.length
        while (i > 0 && (textBeforeCursor[i - 1].isLetter() || textBeforeCursor[i - 1] == '\'')) i--
        return textBeforeCursor.substring(i)
    }

    /**
     * Up to [limit] suggestions for [prefix]: completions in frequency order, matching the typed
     * capitalisation. Empty prefix → a few common sentence starters.
     */
    fun suggest(
        prefix: String,
        limit: Int = 3,
        personal: List<String> = emptyList(),
        lexicon: Lexicon? = null,
        /** What the typed word would be corrected to: shown in the middle, where it stands out. */
        fix: String? = null,
    ): List<String> {
        if (prefix.isEmpty()) return listOf("I", "The", "Thanks").take(limit)
        val lower = prefix.lowercase()
        // The user's own words come first, then common words.
        val common = words.filter { it.startsWith(lower) && it != lower } + lexicon?.complete(lower, limit).orEmpty()
        val matches = (personal.asSequence() + common.asSequence())
            .distinct()
            .take(limit)
            .map { matchCase(it, prefix) }
            .toList()
        // Always offer what was typed, so it can be committed as-is.
        return (listOfNotNull(prefix, fix) + matches).distinct().take(limit)
    }

    private fun matchCase(word: String, typed: String): String = when {
        typed.length > 1 && typed.all { !it.isLetter() || it.isUpperCase() } -> word.uppercase()
        typed.first().isUpperCase() -> word.replaceFirstChar { it.uppercase() }
        else -> word
    }
}
