package com.customkeyboard.utils

object SuggestionEngine {
    private const val MAX_WORD_HISTORY = 500

    private val commonWords = setOf(
        // Top 50 most common English words
        "the", "be", "to", "of", "and", "a", "in", "that", "have",
        "i", "it", "for", "not", "on", "with", "he", "as", "you",
        "do", "at", "this", "but", "his", "by", "from", "they",
        "we", "say", "her", "she", "or", "an", "will", "my", "one",
        "all", "would", "there", "their", "what", "so", "up", "out",
        "if", "about", "who", "get", "which", "go", "me", "when",
        // Additional common words
        "make", "can", "like", "time", "no", "just", "him", "know",
        "take", "people", "into", "year", "your", "good", "some",
        "could", "them", "see", "other", "than", "then", "now", "look",
        "only", "come", "its", "over", "think", "also", "back", "after",
        "use", "two", "how", "our", "work", "first", "well", "way",
        "even", "new", "want", "because", "any", "these", "give", "day",
        "most", "us", "is", "was", "are", "been", "being", "has", "had",
        "does", "did", "should", "would", "could", "may", "might", "must",
        "can", "cannot", "very", "much", "more", "less", "such", "same",
        "both", "each", "every", "either", "neither", "another", "other",
        "such", "same", "much", "many", "few", "several", "more", "most",
        "all", "some", "any", "none", "nothing", "everything", "anything",
        "something", "somewhere", "anywhere", "nowhere", "here", "there",
        "where", "when", "why", "how", "what", "which", "who", "whom",
        "whose", "that", "this", "these", "those", "mine", "yours", "his",
        "hers", "ours", "theirs", "myself", "yourself", "himself", "herself",
        "itself", "ourselves", "yourselves", "themselves", "am", "being",
        "hello", "hi", "hey", "thanks", "thank", "please", "ok", "okay",
        "yes", "no", "sure", "yeah", "cool", "great", "good", "nice"
    )

    private val previousWords = mutableSetOf<String>()

    fun getSuggestions(currentWord: String, previousWords: Set<String> = emptySet()): List<String> {
        if (currentWord.isEmpty()) return emptyList()

        val lowerWord = currentWord.lowercase()

        // Combine common words with previously typed words
        val allWords = commonWords + previousWords

        // Get matching words that start with the current word
        val matches = allWords
            .filter { it.startsWith(lowerWord) && it != lowerWord }
            .take(5)

        return matches
    }

    fun addWordToHistory(word: String) {
        if (word.isNotBlank() && word.length > 2) {
            previousWords.add(word.lowercase().trim())
            // Prevent unbounded memory growth
            if (previousWords.size > MAX_WORD_HISTORY) {
                val toRemove = previousWords.first()
                previousWords.remove(toRemove)
            }
        }
    }

    fun clearHistory() {
        previousWords.clear()
    }
}
