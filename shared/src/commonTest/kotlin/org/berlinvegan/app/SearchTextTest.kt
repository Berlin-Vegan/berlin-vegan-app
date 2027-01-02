package org.berlinvegan.app

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.serialization.Serializable

/** The cases are in `testdata/search.json`. The iOS app has to pass them too. */
class SearchTextTest {

    @Serializable
    private class Cases(val cases: List<Case>)

    @Serializable
    private class Case(val text: String, val finds: List<String>, val misses: List<String>)

    @Test
    fun findsWordsInAnyOrderAndWithoutAccents() {
        for (case in testData<Cases>("search.json").cases) {
            val text = case.text.simplified()
            case.finds.forEach { assertTrue(text.containsWords(it), "$it in ${case.text}") }
            case.misses.forEach { assertFalse(text.containsWords(it), "$it in ${case.text}") }
        }
    }
}
