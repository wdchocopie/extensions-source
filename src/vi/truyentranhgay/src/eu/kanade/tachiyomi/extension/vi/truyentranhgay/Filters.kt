package eu.kanade.tachiyomi.extension.vi.truyentranhgay

import eu.kanade.tachiyomi.source.model.Filter

open class PathFilter(name: String, private val options: List<Pair<String, String?>>) : Filter.Select<String>(name, options.map { it.first }.toTypedArray()) {
    val selected get() = options[state].second
}

class ListFilter :
    PathFilter(
        "Danh sách",
        listOf(
            "Phổ biến nhất" to "/search?sort=popular",
            "Mới nhất" to "/search?sort=newest",
            "Cũ nhất" to "/search?sort=oldest",
            "Đã hoàn thành" to "/truyen-da-hoan",
        ),
    )

// The site has some 400 tags, most of them on one or two manga; these are the common ones and the translation teams.
class GenreFilter :
    PathFilter(
        "Thể loại, nhóm dịch",
        listOf("Tất cả" to null) + listOf(
            "ABO" to "abo",
            "BL" to "bl",
            "Công chiếm hữu" to "cong-chiem-huu",
            "Công hối hận" to "cong-hoi-han",
            "Công mưu mô" to "cong-muu-mo",
            "Công sở" to "cong-so",
            "Công tài phiệt" to "cong-tai-phiet",
            "Cường công" to "cuong-cong",
            "Cường thụ" to "cuong-thu",
            "Giới giải trí" to "gioi-giai-tri",
            "Hiểu lầm" to "hieu-lam",
            "Hiện đại" to "hien-dai",
            "Manhwa" to "manhwa",
            "Mĩ nam công" to "mi-nam-cong",
            "Mĩ nam thụ" to "mi-nam-thu",
            "Mĩ nhân công" to "mi-nhan-cong",
            "Mĩ nhân thụ" to "mi-nhan-thu",
            "Niên hạ công" to "nien-ha-cong",
            "Niên thượng công" to "nien-thuong-cong",
            "Omegaverse" to "omegaverse",
            "Quan hệ hợp đồng" to "quan-he-hop-dong",
            "Siêu nhiên" to "sieu-nhien",
            "Thế giới ngầm" to "the-gioi-ngam",
            "Truyện ngắn" to "truyen-ngan",
            "Tái ngộ" to "tai-ngo",
            "Tình đơn phương" to "tinh-don-phuong",
            "Nhóm Cbunu" to "cbunu",
            "Nhóm Dưa Leo Truyện" to "dualeotruyen",
            "Nhóm Lazy Team" to "lazyteam",
            "Nhóm Navy Team" to "navyteam",
            "Nhóm Quả Anh Đào Cuteo" to "qua-anh-dao-cuteo",
            "Nhóm Roads Team" to "roadsteam",
            "Nhóm Sany Team" to "sanyteam",
        ).map { (name, slug) -> name to "/the-loai/$slug" },
    )
