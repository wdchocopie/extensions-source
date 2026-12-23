package eu.kanade.tachiyomi.extension.vi.vivicomi

import eu.kanade.tachiyomi.source.model.Filter
import eu.kanade.tachiyomi.source.model.FilterList
import keiyoushi.annotation.Source
import keiyoushi.network.Fetch
import keiyoushi.network.get
import keiyoushi.network.rateLimit
import keiyoushi.source.KeiSource
import keiyoushi.source.model.MangasPage
import keiyoushi.source.model.Page
import keiyoushi.source.model.SChapter
import keiyoushi.source.model.SManga
import keiyoushi.source.model.SMangaUpdate
import keiyoushi.utils.asJsoup
import keiyoushi.utils.firstInstanceOrNull
import keiyoushi.utils.parseCount
import keiyoushi.utils.toMarkdown
import keiyoushi.utils.tryParseDate
import kotlinx.serialization.json.JsonElement
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import org.jsoup.nodes.Document
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.time.Duration.Companion.seconds

@Source
abstract class ViViComi : KeiSource() {

    // The site has one listing, sorted by latest update.
    override val supportsLatest get() = false

    override fun OkHttpClient.Builder.configureClient() = rateLimit(2, 1.seconds) { it.host == baseUrl.toHttpUrl().host }

    override suspend fun getPopularMangaList(page: Int): MangasPage = getMangaList("$baseUrl/tim-kiem-nang-cao".toHttpUrl(), page)

    override suspend fun getLatestMangaList(page: Int): MangasPage = throw UnsupportedOperationException()

    override suspend fun getSearchMangaList(page: Int, query: String, filters: FilterList): MangasPage {
        val genre = filters.firstInstanceOrNull<GenreFilter>()?.selected
        val url = when {
            query.isNotBlank() -> "$baseUrl/tim-kiem-nang-cao".toHttpUrl().newBuilder().addQueryParameter("keyword", query).build()
            genre != null -> "$baseUrl/the-loai/$genre".toHttpUrl()
            else -> "$baseUrl/tim-kiem-nang-cao".toHttpUrl()
        }

        return getMangaList(url, page)
    }

    private suspend fun getMangaList(url: HttpUrl, page: Int): MangasPage {
        val document = client.get(url.newBuilder().addQueryParameter("page", page.toString()).build(), Fetch.DOCUMENT).asJsoup()

        val mangas = document.select(".comic-item-box").mapNotNull { card ->
            val link = card.selectFirst("a:has(h3.comic-title)") ?: return@mapNotNull null

            SManga(
                url = link.absUrl("href").toHttpUrl().pathSegments[0],
                title = link.text(),
                thumbnailUrl = card.selectFirst(".comic-img img")?.absUrl("data-src"),
            )
        }

        return MangasPage(mangas, document.selectFirst("a[href*='page=${page + 1}']") != null)
    }

    override suspend fun getMangaByUrl(url: HttpUrl): SManga? {
        if (url.host != baseUrl.toHttpUrl().host) return null
        val slug = url.pathSegments[0].takeIf { it.isNotEmpty() && it !in RESERVED_PATHS } ?: return null

        return getMangaUpdate(SManga(url = slug, title = ""), emptyList(), fetchDetails = true, fetchChapters = false).manga()
    }

    override fun getMangaUrl(manga: SManga) = "$baseUrl/${manga.url}"

    override suspend fun getMangaUpdate(
        manga: SManga,
        chapters: List<SChapter>,
        fetchDetails: Boolean,
        fetchChapters: Boolean,
    ): SMangaUpdate {
        val document = client.get(getMangaUrl(manga), Fetch.DOCUMENT).asJsoup()
        val details = parseDetails(document, manga.url)

        return SMangaUpdate(details, parseChapters(document, details.title))
    }

    private fun parseDetails(document: Document, slug: String) = SManga(
        url = slug,
        title = document.selectFirst("h1.info-title")!!.text(),
        altTitles = listOfNotNull(document.info("Tên khác")),
        thumbnailUrl = document.selectFirst("img.img-thumbnail")?.absUrl("data-src"),
        author = document.info("Tác giả"),
        status = when (document.info("Tình trạng")) {
            "Đang tiến hành" -> SManga.Status.ONGOING
            "Đã hoàn thành" -> SManga.Status.COMPLETED
            else -> SManga.Status.UNKNOWN
        },
        description = document.selectFirst(".vivi-copy")?.toMarkdown(),
        genres = document.select(".comic-info .tags a").map { it.text() },
        stats = SManga.Stats(views = document.info("Tổng lượt đọc")?.parseCount()),
    )

    private fun Document.info(label: String) = selectFirst(".comic-intro-text strong:contains($label) + span")?.text()
        ?.takeIf { it != "Đang cập nhật" }

    private fun parseChapters(document: Document, mangaTitle: String): List<SChapter> {
        val team = listOfNotNull(document.info("Nhóm dịch"))

        return document.select("tr:has(a[data-vivi-chapter-slug])").map { row ->
            val link = row.selectFirst("a[data-vivi-chapter-slug]")!!
            // The name starts with the title, cut short when it is long: Khi Tôi Xuyên Vào [...] – Chap 91
            val name = link.attr("data-chapter-name").removePrefix("$mangaTitle – ").substringAfter("[...] – ")

            SChapter(
                url = link.absUrl("href").toHttpUrl().pathSegments.joinToString("/"),
                name = if (name.first().isDigit()) "Chap $name" else name,
                scanlators = team,
                dateUpload = dateFormat.tryParseDate(row.selectFirst("td:last-child")?.text()),
            )
        }
    }

    override fun getChapterUrl(chapter: SChapter) = "$baseUrl/${chapter.url}"

    override suspend fun getPageList(chapter: SChapter): List<Page> = client.get(getChapterUrl(chapter), Fetch.DOCUMENT).asJsoup()
        .select("#view-chapter img[data-chapter-page]")
        .mapIndexed { index, image -> Page(index, imageUrl = image.absUrl("src")) }

    override fun getFilterList(data: JsonElement?) = FilterList(
        Filter.Header("Bộ lọc bị bỏ qua khi tìm kiếm bằng tên"),
        GenreFilter(),
    )

    private val dateFormat = DateTimeFormatter.ofPattern("dd/MM/yyyy", Locale.ROOT).withZone(ZoneId.of("Asia/Ho_Chi_Minh"))
}

private val RESERVED_PATHS = setOf("the-loai", "tim-kiem-nang-cao", "random", "truyen-dang-theo-doi", "lich-su", "dang-ky")
