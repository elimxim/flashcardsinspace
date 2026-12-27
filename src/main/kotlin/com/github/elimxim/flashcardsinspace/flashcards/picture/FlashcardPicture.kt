package com.github.elimxim.flashcardsinspace.flashcards.picture

import com.github.elimxim.flashcardsinspace.flashcards.Flashcard
import com.github.elimxim.flashcardsinspace.flashcards.FlashcardSide
import jakarta.persistence.*
import org.hibernate.annotations.JdbcTypeCode
import org.hibernate.type.SqlTypes
import java.time.ZonedDateTime
import kotlin.math.roundToInt

@Entity
@Table(name = "flashcard_picture")
class FlashcardPicture(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long = 0,

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    var side: FlashcardSide,

    @Column(nullable = false)
    var mimeType: String,

    @JdbcTypeCode(SqlTypes.VARBINARY)
    @Column(nullable = false)
    var pictureData: ByteArray,

    @Column(nullable = false)
    var pictureSize: Long,

    @Column(nullable = false)
    var width: Int,

    @Column(nullable = false)
    var height: Int,

    @Column(nullable = false)
    var uploadedAt: ZonedDateTime,

    @Column(nullable = true)
    var lastUpdatedAt: ZonedDateTime? = null,

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "flashcard_id", referencedColumnName = "id")
    var flashcard: Flashcard,
)

fun FlashcardPicture.sizeKB(): Int {
    return (pictureSize / 1024.0).roundToInt()
}

interface FlashcardPictureMetadata {
    fun getPictureId(): Long
    fun getSide(): FlashcardSide
    fun getFlashcardId(): Long
    fun getWidth(): Int
    fun getHeight(): Int
}
