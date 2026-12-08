package __PACKAGE__.feature.home

import __PACKAGE__.core.model.Greeting
import __PACKAGE__.core.testing.MainDispatcherRule
import __PACKAGE__.core.testing.TestGreetingRepository
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test

class HomeViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repository = TestGreetingRepository(Greeting(name = "테스트"))
    private lateinit var viewModel: HomeViewModel

    // viewModelScope 가 테스트 디스패처를 쓰도록 규칙이 Main 을 바꾼 뒤에 만든다
    @Before
    fun setUp() {
        viewModel = HomeViewModel(repository)
    }

    @Test
    fun `구독 전에는 로딩 상태다`() {
        assertEquals(HomeUiState.Loading, viewModel.uiState.value)
    }

    @Test
    fun `저장소의 인사를 화면 상태로 바꾼다`() = runTest {
        backgroundScope.launch(mainDispatcherRule.testDispatcher) { viewModel.uiState.collect() }

        assertEquals(HomeUiState.Ready(title = "테스트", message = "테스트 에 오신 것을 환영합니다"), viewModel.uiState.value)
    }

    @Test
    fun `인사 버튼을 누르면 저장소에 인사하고 화면 상태가 바뀐다`() = runTest {
        backgroundScope.launch(mainDispatcherRule.testDispatcher) { viewModel.uiState.collect() }

        viewModel.waveButtonTapped()

        assertEquals(1, repository.waveCallCount)
        assertEquals(HomeUiState.Ready(title = "테스트", message = "테스트 에서 1번 인사했습니다"), viewModel.uiState.value)
    }
}
