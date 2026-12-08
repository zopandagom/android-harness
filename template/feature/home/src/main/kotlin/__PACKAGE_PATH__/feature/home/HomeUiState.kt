package __PACKAGE__.feature.home

/** 화면이 그리는 상태 전부. ViewModel 이 만들고 화면은 읽기만 한다. */
sealed interface HomeUiState {
    data object Loading : HomeUiState

    data class Ready(val title: String, val message: String) : HomeUiState
}
