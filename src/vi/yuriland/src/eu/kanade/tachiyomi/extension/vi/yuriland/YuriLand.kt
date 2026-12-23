package eu.kanade.tachiyomi.extension.vi.yuriland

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
import keiyoushi.utils.tryParse
import kotlinx.serialization.json.JsonElement
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import org.jsoup.nodes.Document
import org.jsoup.nodes.Element
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

@Source
abstract class YuriLand : KeiSource() {

    override fun OkHttpClient.Builder.configureClient() = rateLimit(2, 1.seconds) { it.host == baseUrl.toHttpUrl().host }

    override suspend fun getPopularMangaList(page: Int): MangasPage = getMangaList("filter", page, "sort" to "views")

    override suspend fun getLatestMangaList(page: Int): MangasPage = getMangaList("latest-updated", page)

    override suspend fun getSearchMangaList(page: Int, query: String, filters: FilterList): MangasPage {
        if (query.isNotBlank()) return getMangaList("search", page, "keyword" to query)

        // The site's own form fails with a 500 once a genre is picked, so genres go through their own pages.
        filters.firstInstanceOrNull<GenreFilter>()?.selected?.takeIf { it.isNotEmpty() }?.let { return getMangaList("genres/$it", page) }

        return getMangaList(
            "filter",
            page,
            "sort" to (filters.firstInstanceOrNull<SortFilter>()?.selected ?: "views"),
            "status" to filters.firstInstanceOrNull<StatusFilter>()?.selected.orEmpty(),
            "chapter_count" to (filters.firstInstanceOrNull<ChapterCountFilter>()?.selected ?: "0"),
        )
    }

    private suspend fun getMangaList(path: String, page: Int, vararg query: Pair<String, String>): MangasPage {
        val url = "$baseUrl/$path".toHttpUrl().newBuilder().apply {
            if (page > 1) addPathSegment(page.toString())
            query.forEach { (name, value) -> addQueryParameter(name, value) }
        }.build()
        val document = client.get(url, Fetch.DOCUMENT).asJsoup()

        val mangas = document.select("article.book").mapNotNull { card ->
            val link = card.selectFirst("h3 a") ?: return@mapNotNull null

            SManga(
                url = link.absUrl("href").toHttpUrl().pathSegments[1],
                title = link.text(),
                thumbnailUrl = card.selectFirst(".cover img")?.absUrl("src"),
            )
        }

        return MangasPage(mangas, document.selectFirst("a[rel=next]") != null)
    }

    override suspend fun getMangaByUrl(url: HttpUrl): SManga? {
        if (url.host != baseUrl.toHttpUrl().host || url.pathSegments[0] != "manga") return null
        val slug = url.pathSegments.getOrNull(1)?.takeIf { it.isNotEmpty() } ?: return null

        return getMangaUpdate(SManga(url = slug, title = ""), emptyList(), fetchDetails = true, fetchChapters = false).manga()
    }

    override fun getMangaUrl(manga: SManga) = "$baseUrl/manga/${manga.url}"

    override suspend fun getMangaUpdate(
        manga: SManga,
        chapters: List<SChapter>,
        fetchDetails: Boolean,
        fetchChapters: Boolean,
    ): SMangaUpdate {
        val document = client.get(getMangaUrl(manga), Fetch.DOCUMENT).asJsoup()
        val team = listOfNotNull(document.info("Nhóm dịch"))

        return SMangaUpdate(
            manga = parseDetails(document, manga.url),
            chapters = document.select("#chapter-list li").map { parseChapter(it, team) },
        )
    }

    private fun parseDetails(document: Document, slug: String) = SManga(
        url = slug,
        title = document.selectFirst("article.detail h1")!!.text(),
        altTitles = document.selectFirst(".alt-names")?.text()?.removePrefix("Tên khác:")?.split(',')?.map { it.trim() }.orEmpty(),
        thumbnailUrl = document.selectFirst("article.detail .cover img")?.absUrl("src"),
        author = document.info("Tác giả"),
        status = when (document.selectFirst(".stats > span")?.text()?.lowercase()) {
            "đang tiến hành" -> SManga.Status.ONGOING
            "hoàn thành" -> SManga.Status.COMPLETED
            "tạm ngưng" -> SManga.Status.ON_HIATUS
            "đã hủy" -> SManga.Status.CANCELLED
            else -> SManga.Status.UNKNOWN
        },
        description = document.selectFirst(".desc-body")?.takeUnless { it.text().startsWith(PLACEHOLDER) }?.toMarkdown(),
        genres = document.select(".genre-tags a").map { it.text() },
        stats = SManga.Stats(
            views = document.selectFirst(".stats [title=Lượt xem]")?.text()?.parseCount(),
            followers = document.selectFirst("[data-follow-count]")?.text()?.parseCount(),
        ),
    )

    private fun Document.info(label: String) = selectFirst(".meta-rows div:has(dt:contains($label)) dd")?.text()
        ?.takeIf { it != PLACEHOLDER }

    private fun parseChapter(element: Element, team: List<String>) = SChapter(
        url = element.selectFirst("a")!!.absUrl("href").toHttpUrl().pathSegments.drop(1).joinToString("/"),
        name = element.selectFirst(".ch-name")!!.text(),
        scanlators = team,
        dateUpload = Instant.tryParse(element.selectFirst("time")?.attr("datetime")),
    )

    override fun getChapterUrl(chapter: SChapter) = "$baseUrl/manga/${chapter.url}"

    override suspend fun getPageList(chapter: SChapter): List<Page> = client.get(getChapterUrl(chapter), Fetch.DOCUMENT).asJsoup()
        .select(".reader-pages img")
        .mapIndexed { index, image -> Page(index, imageUrl = image.absUrl("src")) }

    override fun getFilterList(data: JsonElement?) = FilterList(
        Filter.Header("Bộ lọc bị bỏ qua khi tìm kiếm bằng tên"),
        SortFilter(),
        StatusFilter(),
        ChapterCountFilter(),
        Filter.Header("Chọn thể loại thì các mục ở trên bị bỏ qua"),
        GenreFilter(),
    )
}

private const val PLACEHOLDER = "Đang cập nhật"
