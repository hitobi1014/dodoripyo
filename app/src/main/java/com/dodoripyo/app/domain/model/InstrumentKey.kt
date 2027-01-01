package com.dodoripyo.app.domain.model

/**
 * 악기의 조. 악보의 C를 불었을 때 실제로 나는 음이다. 악보의 음은 실음보다 반음 [semitones]개만큼 위다(옥타브는 빼고 센다).
 * 설정과 백업에 이름으로 남으므로 이름을 바꾸거나 지우지 않는다.
 */
enum class InstrumentKey(val semitones: Int) { C(0), B_FLAT(2), E_FLAT(9), F(7), A(3), G(5) }
