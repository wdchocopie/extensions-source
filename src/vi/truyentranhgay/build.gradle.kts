import io.github.keiyoushi.gradle.api.ContentWarning

plugins {
    alias(kei.plugins.extension)
}

keiyoushi {
    name = "TruyenTranhGay"
    versionCode = 0
    contentWarning = ContentWarning.NSFW

    source {
        lang = "vi"
        baseUrl = "https://truyentranhgay.org"
    }

    deeplink {
        path("/truyen/..*")
    }
}
