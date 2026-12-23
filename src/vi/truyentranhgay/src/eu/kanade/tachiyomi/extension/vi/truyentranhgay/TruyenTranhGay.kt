package eu.kanade.tachiyomi.extension.vi.truyentranhgay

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
import keiyoushi.utils.selectLast
import keiyoushi.utils.tryParseDate
import kotlinx.serialization.json.JsonElement
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import org.jsoup.nodes.Document
import org.jsoup.nodes.Element
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.time.Duration.Companion.seconds

@Source
abstract class TruyenTranhGay : KeiSource() {

    override fun OkHttpClient.Builder.configureClient() = rateLimit(2, 1.seconds) { it.host == baseUrl.toHttpUrl().host }

    override suspend fun getPopularMangaList(page: Int): MangasPage = getMangaList("$baseUrl/search?sort=popular".toHttpUrl(), page)

    override suspend fun getLatestMangaList(page: Int): MangasPage = getMangaList("$baseUrl/search?sort=newest".toHttpUrl(), page)

    override suspend fun getSearchMangaList(page: Int, query: String, filters: FilterList): MangasPage {
        val url = if (query.isNotBlank()) {
            "$baseUrl/search".toHttpUrl().newBuilder().addQueryParameter("q", query).build()
        } else {
            val path = filters.firstInstanceOrNull<GenreFilter>()?.selected
                ?: filters.firstInstanceOrNull<ListFilter>()?.selected
                ?: "/search?sort=popular"
            "$baseUrl$path".toHttpUrl()
        }

        return getMangaList(url, page)
    }

    private suspend fun getMangaList(url: HttpUrl, page: Int): MangasPage {
        val document = client.get(url.newBuilder().addQueryParameter("page", page.toString()).build(), Fetch.DOCUMENT).asJsoup()

        val mangas = document.select("a.comic-link").mapNotNull { link ->
            SManga(
                url = link.absUrl("href").toHttpUrl().pathSegments[1],
                title = link.selectFirst("h3")?.text() ?: return@mapNotNull null,
                thumbnailUrl = link.selectFirst("img")?.absUrl("src"),
            )
        }

        return MangasPage(mangas, document.selectFirst("a[href*='page=${page + 1}']") != null)
    }

    override suspend fun getMangaByUrl(url: HttpUrl): SManga? {
        if (url.host != baseUrl.toHttpUrl().host || url.pathSegments[0] != "truyen") return null
        val slug = url.pathSegments.getOrNull(1)?.takeIf { it.isNotEmpty() } ?: return null

        return getMangaUpdate(SManga(url = slug, title = ""), emptyList(), fetchDetails = true, fetchChapters = false).manga()
    }

    override fun getMangaUrl(manga: SManga) = "$baseUrl/truyen/${manga.url}"

    override suspend fun getMangaUpdate(
        manga: SManga,
        chapters: List<SChapter>,
        fetchDetails: Boolean,
        fetchChapters: Boolean,
    ): SMangaUpdate {
        val document = client.get(getMangaUrl(manga), Fetch.DOCUMENT).asJsoup()

        return SMangaUpdate(
            manga = parseDetails(document, manga.url),
            chapters = document.select("#chapter-list-render li a").map(::parseChapter),
        )
    }

    // The description is left out: the site prints the same boilerplate about itself for every manga.
    private fun parseDetails(document: Document, slug: String): SManga {
        // The first h1 is the site's own name.
        val name = document.selectLast("h1")!!.text()

        return SManga(
            url = slug,
            title = name,
            altTitles = document.select("p[class*='lg:text-left']").map { it.text() }.filter { it != PLACEHOLDER },
            thumbnailUrl = document.select("img").firstOrNull { it.attr("alt") == name }?.absUrl("src"),
            author = document.selectFirst("a[href*=/tac-gia/]")?.text()?.takeIf { it != PLACEHOLDER },
            status = document.select("div.rounded-full").firstNotNullOfOrNull {
                when (it.text()) {
                    "Đang tiến hành" -> SManga.Status.ONGOING
                    "Đã hoàn thành" -> SManga.Status.COMPLETED
                    else -> null
                }
            } ?: SManga.Status.UNKNOWN,
            // The menu links to genres too, as plain text instead of badges.
            genres = document.select("a[href*=/the-loai/]:has(div)").map { it.text() },
        )
    }

    private fun parseChapter(element: Element) = SChapter(
        url = element.absUrl("href").toHttpUrl().pathSegments.drop(1).joinToString("/"),
        name = element.selectFirst("span.text-ellipsis")!!.text(),
        dateUpload = dateFormat.tryParseDate(element.selectFirst("span.text-xs")?.text()),
    )

    override fun getChapterUrl(chapter: SChapter) = "$baseUrl/truyen/${chapter.url}"

    override suspend fun getPageList(chapter: SChapter): List<Page> = client.get(getChapterUrl(chapter), Fetch.DOCUMENT).asJsoup()
        .select("img[data-chapter-page]")
        .mapIndexed { index, image -> Page(index, imageUrl = image.absUrl("data-src")) }

    override fun getFilterList(data: JsonElement?) = FilterList(
        Filter.Header("Bộ lọc bị bỏ qua khi tìm kiếm bằng tên"),
        ListFilter(),
        Filter.Header("Chọn thể loại thì danh sách ở trên bị bỏ qua"),
        GenreFilter(),
    )

    private val dateFormat = DateTimeFormatter.ofPattern("dd/MM/yyyy", Locale.ROOT).withZone(ZoneId.of("Asia/Ho_Chi_Minh"))
}

private const val PLACEHOLDER = "Đang cập nhật"
