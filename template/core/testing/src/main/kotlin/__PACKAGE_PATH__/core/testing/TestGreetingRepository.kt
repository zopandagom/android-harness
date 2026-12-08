package __PACKAGE__.core.testing

import __PACKAGE__.core.data.GreetingRepository
import __PACKAGE__.core.model.Greeting
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update

/** 테스트에서 값을 직접 넣고 호출을 확인하는 GreetingRepository 테스트 더블. */
class TestGreetingRepository(initial: Greeting = Greeting(name = "테스트")) : GreetingRepository {
    private val state = MutableStateFlow(initial)

    var waveCallCount: Int = 0
        private set

    override val greeting: StateFlow<Greeting> = state

    override suspend fun wave() {
        waveCallCount += 1
        state.update { it.waved() }
    }

    fun send(greeting: Greeting) {
        state.value = greeting
    }
}
