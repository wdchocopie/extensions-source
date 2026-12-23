package eu.kanade.tachiyomi.extension.vi.truyenvn

import eu.kanade.tachiyomi.source.model.Filter

class StatusFilter : Filter.Select<String>("Tình trạng", STATUSES.map { it.first }.toTypedArray()) {
    val selected get() = STATUSES[state].second
}

class Genre(name: String, val id: String) : Filter.CheckBox(name)

class GenreFilter : Filter.Group<Genre>("Thể loại (khớp một trong các mục đã chọn)", GENRES.map { Genre(it.first, it.second) }) {
    val selected get() = state.filter { it.state }.map { it.id }
}

private val STATUSES = listOf(
    "Tất cả" to null,
    "Đang tiến hành" to "1",
    "Hoàn thành" to "2",
    "Đã hủy" to "3",
    "Tạm ngưng" to "4",
    "Sắp ra mắt" to "5",
)

// The site lists 268 tags, many of them duplicates or used once; these are the common ones.
private val GENRES = listOf(
    "Action" to "13",
    "Adult" to "18",
    "Adventure" to "47",
    "Bí Ẩn" to "140",
    "Chuyển Sinh" to "53",
    "Comedy" to "21",
    "Comic" to "25",
    "Cooking" to "86",
    "Cổ Đại" to "48",
    "Cổ Trang" to "81",
    "Doujinshi" to "55",
    "Drama" to "10",
    "Ecchi" to "24",
    "Fantasy" to "14",
    "Game" to "92",
    "Gender Bender" to "87",
    "Harem" to "23",
    "Historical" to "39",
    "Horror" to "62",
    "Huyền Huyễn" to "70",
    "Hài Hước" to "5",
    "Hệ Thống" to "63",
    "Hồi Quy" to "243",
    "Isekai" to "103",
    "Josei" to "38",
    "Khoa Học" to "177",
    "Kinh Dị" to "97",
    "Kiếm Hiệp" to "173",
    "Lãng Mạn" to "11",
    "Lịch Sử" to "262",
    "Magic" to "95",
    "Manga" to "16",
    "Manhua" to "9",
    "Manhwa" to "1",
    "Martial Arts" to "59",
    "Mature" to "58",
    "Mecha" to "78",
    "Murim" to "241",
    "Mystery" to "36",
    "Mạt Thế" to "212",
    "Ngôn Tình" to "46",
    "One Shot" to "80",
    "Phiêu Lưu" to "49",
    "Psychological" to "40",
    "Romance" to "19",
    "School Life" to "34",
    "Sci-Fi" to "42",
    "Seinen" to "43",
    "Shoujo" to "64",
    "Shounen" to "41",
    "Sinh Tồn" to "258",
    "Slice Of Life" to "35",
    "Smut" to "20",
    "Sports" to "61",
    "Supernatural" to "37",
    "Thriller" to "129",
    "Tiên Hiệp" to "83",
    "Tragedy" to "44",
    "Trinh Thám" to "82",
    "Truyện Màu" to "4",
    "Trọng Sinh" to "91",
    "Tu Tiên" to "101",
    "Tổng Tài" to "213",
    "Võ Hiệp" to "108",
    "Webtoon" to "15",
    "Xuyên Không" to "52",
    "Đam Mỹ" to "3",
    "Đô Thị" to "90",
)
