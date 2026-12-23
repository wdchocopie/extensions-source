import io.github.keiyoushi.gradle.api.ContentWarning

plugins {
    alias(kei.plugins.extension)
}

keiyoushi {
    name = "TruyenTranhManhua"
    versionCode = 0
    contentWarning = ContentWarning.MIXED

    source {
        lang = "vi"
        baseUrl = "https://truyentranhmanhua.org"
    }

    deeplink {
        path("/truyen-tranh/..*")
    }
}
