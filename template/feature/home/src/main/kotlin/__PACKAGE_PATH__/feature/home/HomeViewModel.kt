package __PACKAGE__.feature.home

import __PACKAGE__.core.data.GreetingRepository
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * 단방향 흐름: Repository 의 데이터 → uiState(읽기 전용 StateFlow) → 화면, 화면의 사용자 동작 → 이벤트 함수 → Repository.
 * 바꿀 수 있는 상태(MutableStateFlow 등)는 private 으로 둔다 (lint ExposedMutableViewModelState).
 */
@HiltViewModel
class HomeViewModel @Inject constructor(private val greetingRepository: GreetingRepository) : ViewModel() {
    val uiState: StateFlow<HomeUiState> =
        greetingRepository.greeting
            .map { HomeUiState.Ready(title = it.name, message = it.message) }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000),
                initialValue = HomeUiState.Loading
            )

    fun waveButtonTapped() {
        viewModelScope.launch { greetingRepository.wave() }
    }
}
