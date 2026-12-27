package com.github.elimxim.flashcardsinspace.flashcards.picture

import com.github.elimxim.flashcardsinspace.flashcards.Flashcard
import com.github.elimxim.flashcardsinspace.flashcards.FlashcardSide
import jakarta.persistence.*
import org.hibernate.annotations.JdbcTypeCode
import org.hibernate.type.SqlTypes
import java.time.ZonedDateTime

@Entity
@Table(name = "flashcard_picture_thumbnail")
class FlashcardPictureThumbnail(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long = 0,

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    var side: FlashcardSide,

    @JdbcTypeCode(SqlTypes.VARBINARY)
    @Column(nullable = false)
    var thumbnailData: ByteArray,

    @Column(nullable = false)
    var thumbnailSize: Long,

    @Column(nullable = false)
    var createdAt: ZonedDateTime,

    @Column(nullable = true)
    var lastUpdatedAt: ZonedDateTime? = null,

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "flashcard_id", referencedColumnName = "id")
    var flashcard: Flashcard,

    @OneToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "flashcard_picture_id", referencedColumnName = "id")
    var flashcardPicture: FlashcardPicture,
)
