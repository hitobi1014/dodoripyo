package com.dodoripyo.app.feature.settings

import com.dodoripyo.app.R

/** 배포 파일에 들어가는 오픈소스 하나. [text]는 res/raw의 라이선스 원문이다. */
internal data class OpenSource(val name: Int, val owner: Int, val license: Int, val text: Int)

// 라이브러리나 글꼴을 더하거나 빼면 여기도 고친다. 테스트 전용 라이브러리는 넣지 않는다.
internal val OPEN_SOURCES = listOf(
    OpenSource(
        R.string.library_androidx,
        R.string.license_owner_android,
        R.string.license_apache,
        R.raw.license_apache_2_0
    ),
    OpenSource(
        R.string.library_kotlin,
        R.string.license_owner_jetbrains,
        R.string.license_apache,
        R.raw.license_apache_2_0
    ),
    OpenSource(
        R.string.library_dagger,
        R.string.license_owner_dagger,
        R.string.license_apache,
        R.raw.license_apache_2_0
    ),
    OpenSource(R.string.library_okio, R.string.license_owner_square, R.string.license_apache, R.raw.license_apache_2_0),
    OpenSource(
        R.string.library_guava,
        R.string.license_owner_google,
        R.string.license_apache,
        R.raw.license_apache_2_0
    ),
    OpenSource(
        R.string.library_jsr305,
        R.string.license_owner_jsr305,
        R.string.license_apache,
        R.raw.license_apache_2_0
    ),
    OpenSource(
        R.string.library_jspecify,
        R.string.license_owner_jspecify,
        R.string.license_apache,
        R.raw.license_apache_2_0
    ),
    OpenSource(
        R.string.library_inject,
        R.string.license_owner_inject,
        R.string.license_apache,
        R.raw.license_apache_2_0
    ),
    OpenSource(R.string.library_protobuf, R.string.license_owner_google, R.string.license_bsd3, R.raw.license_protobuf),
    OpenSource(
        R.string.library_pretendard,
        R.string.license_owner_pretendard,
        R.string.license_ofl,
        R.raw.license_ofl_pretendard
    ),
    OpenSource(
        R.string.library_space_grotesk,
        R.string.license_owner_space_grotesk,
        R.string.license_ofl,
        R.raw.license_ofl_space_grotesk
    )
)
