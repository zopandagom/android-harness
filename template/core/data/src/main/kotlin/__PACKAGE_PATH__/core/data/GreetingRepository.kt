package __PACKAGE__.core.data

import __PACKAGE__.core.model.Greeting
import kotlinx.coroutines.flow.Flow

/** 데이터 레이어의 공개 계약. Feature 는 이 인터페이스에만 의존하고, 구현은 Hilt 가 넣는다. */
interface GreetingRepository {
    val greeting: Flow<Greeting>

    suspend fun wave()
}
