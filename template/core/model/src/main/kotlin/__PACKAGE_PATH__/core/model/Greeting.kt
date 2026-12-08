package __PACKAGE__.core.model

/** 인사 상태. 부수효과 없는 도메인 값 타입과 규칙의 예시다 (다른 모듈에 의존하지 않는다). */
data class Greeting(val name: String, val waveCount: Int = 0) {
    val message: String
        get() = if (waveCount == 0) "$name 에 오신 것을 환영합니다" else "$name 에서 ${waveCount}번 인사했습니다"

    /** 인사 횟수가 1 늘어난 새 값을 돌려준다. */
    fun waved(): Greeting = copy(waveCount = waveCount + 1)
}
