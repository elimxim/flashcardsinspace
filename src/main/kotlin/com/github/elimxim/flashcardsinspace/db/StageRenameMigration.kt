package com.github.elimxim.flashcardsinspace.db

import liquibase.change.custom.CustomTaskChange
import liquibase.database.Database
import liquibase.database.jvm.JdbcConnection
import liquibase.exception.ValidationErrors
import liquibase.resource.ResourceAccessor
import org.slf4j.LoggerFactory
import tools.jackson.databind.JsonNode
import tools.jackson.databind.json.JsonMapper
import tools.jackson.databind.node.ArrayNode
import tools.jackson.databind.node.ObjectNode
import java.sql.Connection

private val log = LoggerFactory.getLogger(StageRenameMigration::class.java)

internal val stageRenames = mapOf(
    "UNKNOWN" to "WR",
    "ATTEMPTED" to "AT",
    "OUTER_SPACE" to "SP",
)

private val jsonMapper = JsonMapper()

/**
 * Renames the old stages inside the JSONB columns that keep stage names:
 * the review history of flashcards and the stages of quiz sessions.
 */
class StageRenameMigration : CustomTaskChange {

    private var flashcardsUpdated = 0
    private var sessionsUpdated = 0

    override fun execute(database: Database) {
        val connection = (database.connection as JdbcConnection).underlyingConnection
        flashcardsUpdated = rewrite(connection, "flashcard", "review_history", ::renameHistoryStages)
        sessionsUpdated = rewrite(connection, "review_session", "metadata", ::renameQuizStages)
    }

    private fun rewrite(
        connection: Connection,
        table: String,
        column: String,
        rename: (String) -> String?,
    ): Int {
        // only the rows that mention an old stage name, to skip parsing the rest
        val mentionsOldStage = stageRenames.keys.joinToString(" OR ") { "$column::text LIKE '%\"$it\"%'" }
        val selectSql = "SELECT id, $column::text FROM $table WHERE $mentionsOldStage"
        val updateSql = "UPDATE $table SET $column = CAST(? AS JSONB) WHERE id = ?"

        var updated = 0
        connection.prepareStatement(selectSql).use { select ->
            connection.prepareStatement(updateSql).use { update ->
                select.executeQuery().use { rows ->
                    while (rows.next()) {
                        val renamed = rename(rows.getString(2)) ?: continue
                        update.setString(1, renamed)
                        update.setLong(2, rows.getLong(1))
                        update.executeUpdate()
                        updated++
                    }
                }
            }
        }
        log.info("Renamed old stages in $table.$column of $updated rows")
        return updated
    }

    override fun getConfirmationMessage(): String =
        "Renamed old stages in $flashcardsUpdated flashcard histories and $sessionsUpdated quiz sessions"

    override fun setUp() {}

    override fun setFileOpener(resourceAccessor: ResourceAccessor) {}

    override fun validate(database: Database): ValidationErrors = ValidationErrors()
}

/** `{"history": [{"stage": "S1", ...}]}`; null when nothing changes. */
internal fun renameHistoryStages(json: String): String? {
    val root = jsonMapper.readTree(json)
    val history = root.get("history") as? ArrayNode ?: return null
    var changed = false
    history.forEach { info ->
        val renamed = renamedStage(info.get("stage")) ?: return@forEach
        (info as ObjectNode).put("stage", renamed)
        changed = true
    }
    return if (changed) jsonMapper.writeValueAsString(root) else null
}

/** `{"type": "QUIZ", "stages": ["S1", ...], ...}`; null when nothing changes. */
internal fun renameQuizStages(json: String): String? {
    val root = jsonMapper.readTree(json)
    val stages = root.get("stages") as? ArrayNode ?: return null
    var changed = false
    for (i in 0 until stages.size()) {
        val renamed = renamedStage(stages.get(i)) ?: continue
        stages.set(i, stages.stringNode(renamed))
        changed = true
    }
    return if (changed) jsonMapper.writeValueAsString(root) else null
}

private fun renamedStage(node: JsonNode?): String? =
    if (node != null && node.isString) stageRenames[node.stringValue()] else null
