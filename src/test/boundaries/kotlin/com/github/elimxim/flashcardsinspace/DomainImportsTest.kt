package com.github.elimxim.flashcardsinspace

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import java.io.File

private val ROOT_PACKAGE = App::class.java.packageName

/**
 * What each domain may use besides itself and `shared`. A domain is a folder,
 * and one that is not listed here may use only `shared`.
 */
private val DOMAINS = mapOf(
    "user" to setOf("language"),
    "auth" to setOf("user", "language"),
    "flashcards" to setOf("user", "language", "entity"), // "entity" until chrono, audio and picture have moved
    "review" to setOf("flashcards", "user", "language"),
    "tasks" to setOf("flashcards", "user", "language"),
    "db" to setOf("entity", "service"), // "flashcards" once it has moved
)

/** Not checked. A layer leaves this list when all its code has moved into the domains */
private val OLD_LAYERS = setOf("config", "entity", "schedule", "security", "service", "util", "web")

class DomainImportsTest {
    @Test
    fun `should use only what is allowed`() {
        val root = File("src/main/kotlin", ROOT_PACKAGE.replace('.', '/'))
        val domains = root.listFiles().orEmpty().filter { it.isDirectory && it.name !in OLD_LAYERS }
        assertThat(domains).isNotEmpty()

        val forbidden = domains.flatMap { domain ->
            domain.walk().filter { it.extension == "kt" }.flatMap { file ->
                forbiddenUses(domain.name, file.readText()).map { "${file.relativeTo(root)} uses $it" }
            }
        }

        assertThat(forbidden).isEmpty()
    }

    @Test
    fun `should allow the domain itself, shared, the listed domains and libraries`() {
        val source = """
            package $ROOT_PACKAGE.review
            import $ROOT_PACKAGE.review.quiz.QuizMetadata
            import $ROOT_PACKAGE.shared.web.ApiErrorCode
            import $ROOT_PACKAGE.flashcards.*
            import java.time.LocalDate
        """

        assertThat(forbiddenUses("review", source)).isEmpty()
    }

    @Test
    fun `should forbid a domain that is not allowed`() {
        assertThat(forbiddenUses("flashcards", "import $ROOT_PACKAGE.review.ReviewSession")).containsExactly("review.ReviewSession")
    }

    @Test
    fun `should forbid the old layers and the classes outside the domains`() {
        assertThat(forbiddenUses("user", "import $ROOT_PACKAGE.entity.User")).containsExactly("entity.User")
        assertThat(forbiddenUses("user", "import $ROOT_PACKAGE.AppConfig")).containsExactly("AppConfig")
    }

    @Test
    fun `should allow only shared to a domain that is not listed`() {
        assertThat(forbiddenUses("unknown", "import $ROOT_PACKAGE.shared.web.ApiErrorCode")).isEmpty()
        assertThat(forbiddenUses("unknown", "import $ROOT_PACKAGE.user.User")).containsExactly("user.User")
    }

    @Test
    fun `should forbid every domain to shared`() {
        assertThat(forbiddenUses("shared", "import $ROOT_PACKAGE.user.*")).containsExactly("user")
    }

    @Test
    fun `should forbid a full name used without an import`() {
        val source = "fun last(): $ROOT_PACKAGE.review.ReviewSession? = null"

        assertThat(forbiddenUses("flashcards", source)).containsExactly("review.ReviewSession")
    }
}

private val USE = Regex("""${Regex.escape(ROOT_PACKAGE)}\.(\w+(?:\.\w+)*)""")

private fun forbiddenUses(domain: String, source: String): List<String> {
    val allowed = buildSet {
        addAll(DOMAINS[domain].orEmpty())
        add(domain)
        add("shared")
    }

    return USE.findAll(source)
        .map { it.groupValues[1] }
        .filter { it.substringBefore('.') !in allowed }
        .toList()
}
