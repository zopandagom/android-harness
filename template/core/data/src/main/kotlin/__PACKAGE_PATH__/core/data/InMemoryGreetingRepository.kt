package __PACKAGE__.core.data

import __PACKAGE__.core.model.Greeting
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import javax.inject.Inject
import javax.inject.Singleton

/** 구현은 internal 이라 다른 모듈에서 보이지 않는다. 저장소가 생기면 이 자리를 Room·DataStore 구현으로 바꾼다. */
@Singleton
internal class InMemoryGreetingRepository @Inject constructor() : GreetingRepository {
    private val state = MutableStateFlow(Greeting(name = "__APP_NAME__"))

    override val greeting: StateFlow<Greeting> = state.asStateFlow()

    override suspend fun wave() {
        state.update { it.waved() }
    }
}
