package app.lunarium.data

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MoonWorldQuizRepositoryTest {
    private fun resolveRawFile(name: String): File = listOf(
        File("src/main/res/raw/$name"),
        File("android/app/src/main/res/raw/$name"),
    ).firstOrNull { it.isFile }
        ?: error("Could not locate raw resource $name from ${File(".").absolutePath}")
    @Test
    fun repositoryContains24ValidBilingualQuestions() {
        val questions = MoonWorldQuizRepository.allQuestions()
        assertEquals(24, questions.size)

        val uniqueIds = questions.map { it.id }.toSet()
        assertEquals(24, uniqueIds.size)

        val trueOrMyth = questions.filter { it.kind == QuizKind.TRUE_OR_MYTH }
        val guess = questions.filter { it.kind == QuizKind.GUESS }
        assertEquals(12, trueOrMyth.size)
        assertEquals(12, guess.size)

        val categories = questions.map { it.category }.toSet()
        assertEquals(LunarStoryCategory.entries.toSet(), categories)

        questions.forEach { item ->
            assertTrue("${item.id} promptRu blank", item.promptRu.isNotBlank())
            assertTrue("${item.id} promptEn blank", item.promptEn.isNotBlank())
            assertTrue("${item.id} explanationRu blank", item.explanationRu.isNotBlank())
            assertTrue("${item.id} explanationEn blank", item.explanationEn.isNotBlank())

            val expectedSize = if (item.kind == QuizKind.TRUE_OR_MYTH) 2 else 3
            assertEquals("${item.id} optionsRu size", expectedSize, item.optionsRu.size)
            assertEquals("${item.id} optionsEn size", expectedSize, item.optionsEn.size)
            assertTrue("${item.id} optionsRu non-empty", item.optionsRu.all { it.isNotBlank() })
            assertTrue("${item.id} optionsEn non-empty", item.optionsEn.all { it.isNotBlank() })
            assertTrue("${item.id} correctIndex out of bounds", item.correctIndex in item.optionsRu.indices)
            assertTrue("${item.id} correctIndex out of EN bounds", item.correctIndex in item.optionsEn.indices)
        }
    }

    @Test
    fun classifyFactCategoryCoversScienceMythAndMysteryInRuAndEn() {
        assertEquals(
            LunarStoryCategory.SCIENCE,
            MoonWorldQuizRepository.classifyFactCategory(
                "The average distance from Earth to the Moon is about 384,400 kilometers.",
            ),
        )
        assertEquals(
            LunarStoryCategory.SCIENCE,
            MoonWorldQuizRepository.classifyFactCategory(
                "Среднее расстояние между центрами Земли и Луны составляет около 384 400 километров.",
            ),
        )
        assertEquals(
            LunarStoryCategory.MYTH,
            MoonWorldQuizRepository.classifyFactCategory(
                "Greek myth tells of moon goddess Selene and folklore about werewolves.",
            ),
        )
        assertEquals(
            LunarStoryCategory.MYTH,
            MoonWorldQuizRepository.classifyFactCategory(
                "В греческом мифе богиня Селена ведёт серебряную колесницу, а легенды говорят об оборотнях.",
            ),
        )
        assertEquals(
            LunarStoryCategory.MYSTERY,
            MoonWorldQuizRepository.classifyFactCategory(
                "A speculative hypothesis once suggested a hollow Moon or UFO mystery.",
            ),
        )
        assertEquals(
            LunarStoryCategory.MYSTERY,
            MoonWorldQuizRepository.classifyFactCategory(
                "Полая Луна, гипотеза столкновения и необъяснимые аномалии НЛО волнуют исследователей.",
            ),
        )
    }

    @Test
    fun rawFactDecksHaveBalancedCategoriesInBothLanguages() {
        val ruFacts = resolveRawFile("moon_facts_ru.txt").readLines().map { it.trim() }.filter { it.isNotEmpty() }
        val enFacts = resolveRawFile("moon_facts_en.txt").readLines().map { it.trim() }.filter { it.isNotEmpty() }

        assertEquals(ruFacts.size, enFacts.size)
        assertTrue("Expected >= 320 pairs, got ${ruFacts.size}", ruFacts.size >= 320)

        for ((lang, deck) in listOf("RU" to ruFacts, "EN" to enFacts)) {
            val counts = deck.groupingBy { MoonWorldQuizRepository.classifyFactCategory(it) }.eachCount()
            val total = deck.size.toDouble()
            for (cat in LunarStoryCategory.entries) {
                val ratio = (counts[cat] ?: 0) / total
                assertTrue(
                    "$lang $cat ratio $ratio out of 0.24..0.44 (${counts[cat]}/${deck.size})",
                    ratio in 0.24..0.44,
                )
            }
        }
        ruFacts.indices.forEach { i ->
            assertEquals(
                "Category mismatch at line ${i + 1}: RU=${ruFacts[i]} | EN=${enFacts[i]}",
                MoonWorldQuizRepository.classifyFactCategory(ruFacts[i]),
                MoonWorldQuizRepository.classifyFactCategory(enFacts[i]),
            )
        }
    }
}
