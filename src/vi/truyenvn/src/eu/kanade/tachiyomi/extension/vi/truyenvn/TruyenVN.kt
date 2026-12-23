package eu.kanade.tachiyomi.extension.vi.truyenvn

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
import kotlinx.serialization.json.JsonElement
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import org.jsoup.nodes.Document
import org.jsoup.nodes.Element
import kotlin.time.Clock
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

@Source
abstract class TruyenVN : KeiSource() {

    // Every sort order the site links to returns the same list, latest updates first.
    override val supportsLatest get() = false

    override fun OkHttpClient.Builder.configureClient() = rateLimit(2, 1.seconds) { it.host == baseUrl.toHttpUrl().host }

    override suspend fun getPopularMangaList(page: Int): MangasPage {
        val document = client.get("$baseUrl/truyen-tranh?page=$page", Fetch.DOCUMENT).asJsoup()

        return MangasPage(
            document.select(".page-item-detail").mapNotNull(::parseCard),
            document.selectFirst("a[rel=next]") != null,
        )
    }

    override suspend fun getLatestMangaList(page: Int): MangasPage = throw UnsupportedOperationException()

    override suspend fun getSearchMangaList(page: Int, query: String, filters: FilterList): MangasPage {
        val url = "$baseUrl/tim-kiem".toHttpUrl().newBuilder().apply {
            addQueryParameter("search", query)
            filters.firstInstanceOrNull<StatusFilter>()?.selected?.let { addQueryParameter("state[]", it) }
            filters.firstInstanceOrNull<GenreFilter>()?.selected?.forEach { addQueryParameter("genre[]", it) }
            addQueryParameter("page", page.toString())
        }.build()
        val document = client.get(url, Fetch.DOCUMENT).asJsoup()

        // There are no page links here, only the number of results: 517 cho "one"
        val total = document.selectFirst("h1")?.text()?.substringBefore(' ')?.toIntOrNull() ?: 0

        return MangasPage(document.select(".c-tabs-item__content").mapNotNull(::parseCard), page * 24 < total)
    }

    private fun parseCard(element: Element): SManga? {
        val link = element.selectFirst(".post-title a") ?: return null

        return SManga(
            url = link.absUrl("href").toHttpUrl().pathSegments[1],
            title = link.text(),
            thumbnailUrl = element.selectFirst("img")?.absUrl("src"),
        )
    }

    override suspend fun getMangaByUrl(url: HttpUrl): SManga? {
        if (url.host != baseUrl.toHttpUrl().host || url.pathSegments[0] != "truyen-tranh") return null
        val slug = url.pathSegments.getOrNull(1)?.takeIf { it.isNotEmpty() } ?: return null

        return getMangaUpdate(SManga(url = slug, title = ""), emptyList(), fetchDetails = true, fetchChapters = false).manga()
    }

    override fun getMangaUrl(manga: SManga) = "$baseUrl/truyen-tranh/${manga.url}"

    override suspend fun getMangaUpdate(
        manga: SManga,
        chapters: List<SChapter>,
        fetchDetails: Boolean,
        fetchChapters: Boolean,
    ): SMangaUpdate {
        val document = client.get(getMangaUrl(manga), Fetch.DOCUMENT).asJsoup()

        return SMangaUpdate(
            manga = parseDetails(document, manga.url),
            chapters = document.select("#list_chapter .wp-manga-chapter").map(::parseChapter),
        )
    }

    private fun parseDetails(document: Document, slug: String) = SManga(
        url = slug,
        title = document.selectFirst(".post-title h1")!!.text(),
        thumbnailUrl = document.selectFirst(".summary_image img")?.absUrl("src"),
        status = when (document.selectFirst(".post-status .summary-content")?.text()?.lowercase()) {
            "ongoing" -> SManga.Status.ONGOING
            "completed" -> SManga.Status.COMPLETED
            "canceled" -> SManga.Status.CANCELLED
            "on hold" -> SManga.Status.ON_HIATUS
            "upcoming" -> SManga.Status.UPCOMING
            else -> SManga.Status.UNKNOWN
        },
        description = document.selectFirst(".summary__content")?.toMarkdown(),
        genres = document.select(".genres-content a").map { it.text() },
        // N/A, it has 1,311,872 views
        stats = SManga.Stats(views = document.selectFirst(".summary-content:contains(views)")?.text()?.parseCount()),
    )

    private fun parseChapter(element: Element): SChapter {
        val link = element.selectFirst("a")!!

        return SChapter(
            url = link.absUrl("href").toHttpUrl().pathSegments.drop(1).joinToString("/"),
            name = link.text(),
            dateUpload = parseRelativeDate(element.selectFirst(".chapter-release-date")?.text()),
        )
    }

    private fun parseRelativeDate(date: String?): Long {
        val (amount, unit) = relativeDateRegex.find(date.orEmpty())?.destructured ?: return 0L
        val value = amount.toInt()
        val elapsed = when (unit) {
            "giây" -> value.seconds
            "phút" -> value.minutes
            "giờ" -> value.hours
            "ngày" -> value.days
            "tuần" -> (value * 7).days
            "tháng" -> (value * 30).days
            else -> (value * 365).days
        }

        return (Clock.System.now() - elapsed).toEpochMilliseconds()
    }

    override fun getChapterUrl(chapter: SChapter) = "$baseUrl/truyen-tranh/${chapter.url}"

    override suspend fun getPageList(chapter: SChapter): List<Page> = client.get(getChapterUrl(chapter), Fetch.DOCUMENT).asJsoup()
        .select("img.wp-manga-chapter-img")
        .mapIndexed { index, image -> Page(index, imageUrl = image.absUrl("src")) }

    // The site loads its images with referrerpolicy="no-referrer", and some of the hosts reject any other referrer.
    override fun getImageRequest(page: Page): Request = super.getImageRequest(page).newBuilder()
        .removeHeader("Referer")
        .build()

    override fun getFilterList(data: JsonElement?) = FilterList(StatusFilter(), GenreFilter())

    private val relativeDateRegex = Regex("""(\d+) (giây|phút|giờ|ngày|tuần|tháng|năm)""")
}
