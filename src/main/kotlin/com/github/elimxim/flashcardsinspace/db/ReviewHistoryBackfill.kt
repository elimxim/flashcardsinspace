package com.github.elimxim.flashcardsinspace.db

import liquibase.change.custom.CustomTaskChange
import liquibase.database.Database
import liquibase.database.jvm.JdbcConnection
import liquibase.exception.ValidationErrors
import liquibase.resource.ResourceAccessor
import org.slf4j.LoggerFactory
import tools.jackson.databind.json.JsonMapper
import tools.jackson.databind.node.ArrayNode
import tools.jackson.databind.node.ObjectNode

private val log = LoggerFactory.getLogger(ReviewHistoryBackfill::class.java)

internal val reviewedAtStages = mapOf(
    "S2" to "S1",
    "S3" to "S2",
    "S4" to "S3",
    "S5" to "S4",
    "S6" to "S5",
    "S7" to "S6",
    "SP" to "S7",
    "WR" to "SP",
)

private val learningStages = setOf("S1", "S2", "S3", "S4", "S5", "S6", "S7")

private val jsonMapper = JsonMapper()

class ReviewHistoryBackfill : CustomTaskChange {

    private var flashcardsUpdated = 0

    override fun execute(database: Database) {
        val connection = (database.connection as JdbcConnection).underlyingConnection
        val selectSql = "SELECT id, review_history::text FROM flashcard " +
                "WHERE jsonb_array_length(review_history->'history') > 0"
        val updateSql = "UPDATE flashcard SET review_history = CAST(? AS JSONB), times_attempted = ? WHERE id = ?"

        connection.prepareStatement(selectSql).use { select ->
            connection.prepareStatement(updateSql).use { update ->
                select.executeQuery().use { rows ->
                    while (rows.next()) {
                        val backfilled = backfillReviewHistory(rows.getString(2)) ?: continue
                        update.setString(1, backfilled.json)
                        update.setInt(2, backfilled.timesAttempted)
                        update.setLong(3, rows.getLong(1))
                        update.executeUpdate()
                        flashcardsUpdated++
                    }
                }
            }
        }
        log.info("Backfilled the review history of $flashcardsUpdated flashcards")
    }

    override fun getConfirmationMessage(): String =
        "Backfilled the review history of $flashcardsUpdated flashcards"

    override fun setUp() {}

    override fun setFileOpener(resourceAccessor: ResourceAccessor) {}

    override fun validate(database: Database): ValidationErrors = ValidationErrors()
}

internal data class BackfilledHistory(val json: String, val timesAttempted: Int)

internal fun backfillReviewHistory(json: String): BackfilledHistory? {
    val root = jsonMapper.readTree(json)
    val history = root.get("history") as? ArrayNode ?: return null
    var timesAttempted = 0
    var previouslyMovedTo: String? = null
    history.forEach { info ->
        val movedTo = info.get("stage")?.takeIf { it.isString }?.stringValue() ?: return@forEach
        if (movedTo == "S1") timesAttempted++
        val reviewedAt = if (movedTo == "S1") wrongAnswerStage(previouslyMovedTo) else reviewedAtStages[movedTo]
        reviewedAt?.let { (info as ObjectNode).put("stage", it) }
        previouslyMovedTo = movedTo
    }
    return BackfilledHistory(jsonMapper.writeValueAsString(root), timesAttempted)
}

private fun wrongAnswerStage(previouslyMovedTo: String?): String =
    previouslyMovedTo?.takeIf { it in learningStages } ?: "S1"
