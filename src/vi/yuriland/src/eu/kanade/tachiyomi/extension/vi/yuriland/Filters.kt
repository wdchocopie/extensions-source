package eu.kanade.tachiyomi.extension.vi.yuriland

import eu.kanade.tachiyomi.source.model.Filter

open class SelectFilter(name: String, private val options: List<Pair<String, String>>) : Filter.Select<String>(name, options.map { it.first }.toTypedArray()) {
    val selected get() = options[state].second
}

class SortFilter :
    SelectFilter(
        "Sắp xếp",
        listOf(
            "Xem nhiều nhất" to "views",
            "Mới cập nhật" to "",
            "Hot trong tuần" to "views_week",
            "Hot trong tháng" to "views_month",
            "Mới đăng" to "release-date",
            "Đánh giá cao" to "rating",
            "Tên A → Z" to "az",
        ),
    )

class StatusFilter :
    SelectFilter(
        "Tình trạng",
        listOf(
            "Tất cả" to "",
            "Đang tiến hành" to "on-going",
            "Hoàn thành" to "completed",
            "Tạm ngưng" to "on-hold",
            "Đã hủy" to "canceled",
        ),
    )

class ChapterCountFilter :
    SelectFilter(
        "Số chương",
        listOf(
            "Bất kỳ" to "0",
            "Từ 10 chương" to "10",
            "Từ 30 chương" to "30",
            "Từ 50 chương" to "50",
            "Từ 100 chương" to "100",
        ),
    )

// The site has close to 200 tags; these are the common ones.
class GenreFilter :
    SelectFilter(
        "Thể loại",
        listOf(
            "Tất cả" to "",
            "4-koma" to "4-koma",
            "Action" to "action",
            "Adult Life" to "adult-life",
            "Adventure" to "adventure",
            "Anthology" to "anthology",
            "College" to "college",
            "Comedy" to "comedy",
            "Co-worker" to "co-worker",
            "Crime" to "crime",
            "Dark Fantasy" to "dark-fantasy",
            "Demon" to "demon",
            "Doujinshi" to "doujinshi",
            "Drama" to "drama",
            "Ecchi" to "ecchi",
            "Fantasy" to "fantasy",
            "Full Colour" to "full-colour",
            "Game" to "game",
            "Gender Bender" to "gender-bender",
            "Ghost" to "ghost",
            "Harem" to "harem",
            "Historical" to "historical",
            "Horror" to "horror",
            "Idol" to "idol",
            "Isekai" to "isekai",
            "Love Triangle" to "love-triangle",
            "Magical" to "magical",
            "Maid" to "maid",
            "Manga" to "manga",
            "Manhua" to "manhua",
            "Manhwa" to "manhwa",
            "Marriage" to "marriage",
            "Martial Arts" to "martial-arts",
            "Mecha" to "mecha",
            "Monster Girl" to "monster-girl",
            "Mystery" to "mystery",
            "NSFW" to "nsfw",
            "Office Lady" to "office-lady",
            "Omegaverse" to "omegaverse",
            "Oneshot" to "oneshot",
            "Post-Apocalyptic" to "post-apocalyptic",
        ),
    )
