package eu.kanade.tachiyomi.extension.vi.truyentranhmanhua

import keiyoushi.source.model.SChapter
import keiyoushi.source.model.SManga
import keiyoushi.utils.escapeMarkdown
import keiyoushi.utils.tryParse
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlin.time.Instant

@Serializable
class MangaData(
    val story: List<Manga>,
    @SerialName("list_chap") val chapters: List<Chapter>,
)

@Serializable
class Manga(
    @SerialName("url_comic") private val slug: String,
    @SerialName("name_comic") private val name: String,
    @SerialName("name_orther") private val otherName: String?,
    @SerialName("descript_comic") private val description: String?,
    @SerialName("name_author") private val author: String?,
    private val status: Int?,
    private val views: Long?,
    @SerialName("cate") private val genres: List<Genre> = emptyList(),
) {
    fun toSManga(thumbnail: String?) = SManga(
        url = slug,
        title = name,
        altTitles = listOfNotNull(otherName?.takeIf { it.isNotBlank() && it != name }),
        thumbnailUrl = thumbnail,
        // The site glues its "updating" placeholder to other values: Đang Cập NhậtMộng Tiên Giới
        author = author?.takeUnless { it.startsWith("Đang Cập Nhật", ignoreCase = true) },
        status = when (status) {
            0 -> SManga.Status.ONGOING
            1 -> SManga.Status.COMPLETED
            else -> SManga.Status.UNKNOWN
        },
        description = description?.escapeMarkdown(),
        genres = genres.map { it.name },
        stats = SManga.Stats(views = views),
    )
}

@Serializable
class Genre(@SerialName("name_cate") val name: String)

@Serializable
class Chapter(
    @SerialName("url_chap") private val slug: String,
    @SerialName("name_chap") private val name: String,
    @SerialName("index_chap") val index: Double,
    @SerialName("create_at") private val date: String?,
) {
    fun toSChapter(mangaSlug: String) = SChapter(
        url = "$mangaSlug/$slug",
        name = name,
        dateUpload = Instant.tryParse(date),
    )
}
