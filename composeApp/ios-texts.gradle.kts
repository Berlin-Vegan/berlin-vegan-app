import groovy.json.JsonOutput
import javax.xml.parsers.DocumentBuilderFactory
import org.w3c.dom.Element

/**
 * Writes the texts of the app as a string catalog for Xcode, so that each text exists only once. The items of a list
 * get their index, for example "months_0". A text without a translation is the same in all languages.
 */
@CacheableTask
abstract class ExportTextsForIos : DefaultTask() {

    @get:InputFile
    @get:PathSensitive(PathSensitivity.NONE)
    abstract val english: RegularFileProperty

    @get:InputFile
    @get:PathSensitive(PathSensitivity.NONE)
    abstract val german: RegularFileProperty

    @get:OutputFile
    abstract val catalog: RegularFileProperty

    /** The forms of a text by their quantity. A text without a plural has only one, with an empty name. */
    private fun read(file: File): Map<String, Map<String, String>> = buildMap {
        val root = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(file).documentElement
        root.elements().forEach { element ->
            val name = element.getAttribute("name")
            when (element.tagName) {
                "string" -> put(name, mapOf("" to element.text(name)))
                "plurals" -> put(name, element.elements().associate { it.getAttribute("quantity") to it.text(name) })
                "string-array" -> element.elements().forEachIndexed { index, item ->
                    put("${name}_$index", mapOf("" to item.text(name)))
                }
                else -> throw GradleException("$name: unknown element ${element.tagName}")
            }
        }
    }

    private fun Element.elements(): List<Element> =
        (0 until childNodes.length).map { childNodes.item(it) }.filterIsInstance<Element>()

    private fun Element.text(name: String): String {
        if (elements().isNotEmpty()) throw GradleException("$name: elements inside a text are not supported")
        val text = Escape.replace(textContent) { match ->
            val code = match.groupValues[1]
            when {
                code == "n" -> "\n"
                code.length == 5 -> code.drop(1).toInt(16).toChar().toString()
                else -> throw GradleException("$name: unknown escape ${match.value}")
            }
        }
        // iOS would read the percent sign as the start of a placeholder.
        if (Placeholder in text && '%' in text.replace(Placeholder, "")) {
            throw GradleException("$name: a percent sign next to a placeholder is not supported")
        }
        return text
    }

    private fun placeholders(text: String) = Placeholder.findAll(text).map { it.value }.toSet()

    private fun unit(text: String): Map<String, Any> {
        val value = Placeholder.replace(text) { "%${it.groupValues[1]}\$${if (it.groupValues[2] == "s") "@" else "lld"}" }
        return mapOf("stringUnit" to mapOf("state" to "translated", "value" to value))
    }

    private fun localization(forms: Map<String, String>): Map<String, Any> =
        forms[""]?.let(::unit) ?: mapOf("variations" to mapOf("plural" to forms.mapValues { unit(it.value) }))

    @TaskAction
    fun export() {
        val englishTexts = read(english.get().asFile)
        val germanTexts = read(german.get().asFile)
        val unknown = germanTexts.keys - englishTexts.keys
        if (unknown.isNotEmpty()) throw GradleException("Only in German: $unknown")

        val strings = englishTexts.toSortedMap().mapValues { (name, forms) ->
            val translated = germanTexts[name] ?: forms
            // A placeholder of another type would crash the app.
            if ((forms.values + translated.values).map(::placeholders).toSet().size > 1) {
                throw GradleException("$name: the placeholders differ")
            }
            mapOf(
                // Otherwise Xcode removes texts that it does not find in the code.
                "extractionState" to "manual",
                "localizations" to mapOf("de" to localization(translated), "en" to localization(forms)),
            )
        }
        val content = mapOf("sourceLanguage" to "en", "strings" to strings, "version" to "1.0")
        // The file is in the repository, so umlauts should stay readable.
        catalog.get().asFile.writeText(JsonOutput.prettyPrint(JsonOutput.toJson(content), true) + "\n")
    }

    private companion object {
        val Escape = Regex("""\\(u[0-9a-fA-F]{4}|.)""")
        val Placeholder = Regex("""%(\d)\$([sd])""")
    }
}

tasks.register<ExportTextsForIos>("exportTextsForIos") {
    group = "ios"
    description = "Writes the texts of the app as a string catalog for Xcode."
    val texts = layout.projectDirectory.dir("src/commonMain/composeResources")
    english = texts.file("values/strings.xml")
    german = texts.file("values-de/strings.xml")
    catalog = rootProject.layout.projectDirectory.file("ios/BerlinVegan/Localizable.xcstrings")
}
