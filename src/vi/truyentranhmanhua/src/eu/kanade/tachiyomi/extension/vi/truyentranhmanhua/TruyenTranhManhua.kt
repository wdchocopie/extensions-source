package eu.kanade.tachiyomi.extension.vi.truyentranhmanhua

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
import keiyoushi.utils.extractNextJs
import keiyoushi.utils.firstInstanceOrNull
import kotlinx.serialization.json.JsonElement
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import kotlin.time.Duration.Companion.seconds

@Source
abstract class TruyenTranhManhua : KeiSource() {

    override fun OkHttpClient.Builder.configureClient() = rateLimit(2, 1.seconds) { it.host == baseUrl.toHttpUrl().host }

    override suspend fun getPopularMangaList(page: Int): MangasPage = getMangaList(browseUrl(sort = "2"), page)

    override suspend fun getLatestMangaList(page: Int): MangasPage = getMangaList(browseUrl(sort = "0"), page)

    override suspend fun getSearchMangaList(page: Int, query: String, filters: FilterList): MangasPage {
        val url = if (query.isNotBlank()) {
            "$baseUrl/truyen-tranh/tim-kiem".toHttpUrl().newBuilder()
                .addQueryParameter("type", "comic")
                .addQueryParameter("key", query)
                .build()
        } else {
            browseUrl(
                sort = filters.firstInstanceOrNull<SortFilter>()?.selected ?: "2",
                status = filters.firstInstanceOrNull<StatusFilter>()?.selected ?: "2",
                genre = filters.firstInstanceOrNull<GenreFilter>()?.selected ?: "0",
            )
        }

        return getMangaList(url, page)
    }

    private fun browseUrl(sort: String, status: String = "2", genre: String = "0") = "$baseUrl/truyen-tranh/tim-truyen".toHttpUrl().newBuilder()
        .addQueryParameter("status", status)
        .addQueryParameter("sort", sort)
        .addQueryParameter("cate", genre)
        .build()

    private suspend fun getMangaList(url: HttpUrl, page: Int): MangasPage {
        val document = client.get(url.newBuilder().addQueryParameter("page", page.toString()).build(), Fetch.DOCUMENT).asJsoup()

        val mangas = document.select("a[title][href^=/truyen-tranh/]:has(img)").map { link ->
            SManga(
                url = link.absUrl("href").toHttpUrl().pathSegments[1],
                title = link.attr("title"),
                thumbnailUrl = link.selectFirst("img")?.absUrl("src"),
            )
        }

        return MangasPage(mangas, document.selectFirst("a[href*='page=${page + 1}']") != null)
    }

    override suspend fun getMangaByUrl(url: HttpUrl): SManga? {
        if (url.host != baseUrl.toHttpUrl().host || url.pathSegments[0] != "truyen-tranh") return null
        val slug = url.pathSegments.getOrNull(1)?.takeIf { it.isNotEmpty() && it !in LISTING_PATHS } ?: return null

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
        // The page only renders the first chapters; the full list is in its data.
        val data = document.extractNextJs<MangaData>()!!

        return SMangaUpdate(
            manga = data.story.first().toSManga(document.selectFirst("img[src*='/${manga.url}.']")?.absUrl("src")),
            chapters = data.chapters.sortedByDescending { it.index }.map { it.toSChapter(manga.url) },
        )
    }

    override fun getChapterUrl(chapter: SChapter) = "$baseUrl/truyen-tranh/${chapter.url}"

    override suspend fun getPageList(chapter: SChapter): List<Page> = client.get(getChapterUrl(chapter), Fetch.DOCUMENT).asJsoup()
        .select("#content-chapter img")
        .mapIndexed { index, image -> Page(index, imageUrl = image.absUrl("src")) }

    override fun getFilterList(data: JsonElement?) = FilterList(
        Filter.Header("Bộ lọc bị bỏ qua khi tìm kiếm bằng tên"),
        SortFilter(),
        StatusFilter(),
        GenreFilter(),
    )
}

private val LISTING_PATHS = setOf("the-loai", "tim-kiem", "tim-truyen")
