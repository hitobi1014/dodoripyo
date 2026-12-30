package com.dodoripyo.app.core.database.entity

// DB에는 이름 문자열로 저장된다. 이름을 바꾸면 Migration이 필요하다.

enum class BpmBasis { BEAT, DOTTED }

enum class ClickSound { CLICK, WOOD, ELECTRONIC, COWBELL, CLAVES, RIMSHOT, HIHAT, SHAKER, TRIANGLE, MARIMBA }

enum class CategoryKind { SONG, BOOK, CUSTOM }

enum class PracticeItemType { REPS, TIME }

enum class SessionStatus { IN_PROGRESS, DONE }

enum class SessionSource { LIVE, MANUAL }
