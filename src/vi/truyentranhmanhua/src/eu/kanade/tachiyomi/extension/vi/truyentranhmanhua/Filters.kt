package eu.kanade.tachiyomi.extension.vi.truyentranhmanhua

import eu.kanade.tachiyomi.source.model.Filter

open class SelectFilter(name: String, private val options: List<Pair<String, String>>) : Filter.Select<String>(name, options.map { it.first }.toTypedArray()) {
    val selected get() = options[state].second
}

class SortFilter :
    SelectFilter(
        "Sắp xếp",
        listOf(
            "Xem nhiều nhất" to "2",
            "Mới cập nhật" to "0",
            "Truyện mới" to "1",
            "Nhiều chương nhất" to "3",
        ),
    )

class StatusFilter :
    SelectFilter(
        "Tình trạng",
        listOf(
            "Tất cả" to "2",
            "Đang ra" to "0",
            "Hoàn thành" to "1",
        ),
    )

class GenreFilter :
    SelectFilter(
        "Thể loại",
        listOf(
            "Tất cả" to "0",
            "Action" to "1",
            "Adult" to "2",
            "Adventure" to "3",
            "Anime" to "4",
            "Chuyển Sinh" to "5",
            "Comedy" to "6",
            "Comic" to "7",
            "Cooking" to "8",
            "Cổ Đại" to "9",
            "Doujinshi" to "10",
            "Drama" to "11",
            "Đam Mỹ" to "12",
            "Ecchi" to "13",
            "Fantasy" to "14",
            "Harem" to "15",
            "Historical" to "16",
            "Horror" to "17",
            "Josei" to "18",
            "Live action" to "19",
            "Manga" to "20",
            "Manhua" to "21",
            "Manhwa" to "22",
            "Martial Arts" to "23",
            "Mature" to "24",
            "Mecha" to "25",
            "Mystery" to "26",
            "Ngôn Tình" to "27",
            "One shot" to "28",
            "Psychological" to "29",
            "Romance" to "30",
            "School Life" to "31",
            "Sci-fi" to "32",
            "Seinen" to "33",
            "Shoujo" to "34",
            "Shoujo Ai" to "35",
            "Shounen" to "36",
            "Shounen Ai" to "37",
            "Slice of Life" to "38",
            "Smut" to "39",
            "Soft Yaoi" to "40",
            "Soft Yuri" to "41",
            "Sports" to "42",
            "Supernatural" to "43",
            "Thiếu Nhi" to "44",
            "Tragedy" to "45",
            "Trinh Thám" to "46",
            "Truyện scan" to "47",
            "Truyện Màu" to "48",
            "Webtoon" to "49",
            "Xuyên Không" to "50",
            "Khác" to "51",
        ),
    )
