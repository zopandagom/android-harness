package __PACKAGE__.feature.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle

/** 진입점: ViewModel 을 받아 상태를 구독하고 이벤트를 연결한다. */
@Composable
fun HomeRoute(modifier: Modifier = Modifier, viewModel: HomeViewModel = hiltViewModel()) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    HomeScreen(uiState = uiState, onWaveClick = viewModel::waveButtonTapped, modifier = modifier)
}

/** 상태를 그리기만 하고, 사용자 동작은 콜백으로 넘긴다. ViewModel 없이 미리 보기·UI 테스트를 할 수 있다. */
@Composable
fun HomeScreen(uiState: HomeUiState, onWaveClick: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        when (uiState) {
            HomeUiState.Loading -> CircularProgressIndicator()

            is HomeUiState.Ready -> {
                Text(text = uiState.title, style = MaterialTheme.typography.headlineMedium)
                Text(text = uiState.message, modifier = Modifier.testTag("home_message"))
                Button(onClick = onWaveClick) { Text(text = "인사하기") }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun HomeScreenPreview() {
    MaterialTheme {
        HomeScreen(uiState = HomeUiState.Ready(title = "미리 보기", message = "미리 보기 에 오신 것을 환영합니다"), onWaveClick = {})
    }
}
