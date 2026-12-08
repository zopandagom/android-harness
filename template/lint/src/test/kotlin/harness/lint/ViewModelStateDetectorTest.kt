package harness.lint

import com.android.tools.lint.checks.infrastructure.LintDetectorTest.kotlin
import com.android.tools.lint.checks.infrastructure.TestLintTask.lint
import org.junit.Test

class ViewModelStateDetectorTest {
    private val stubs =
        arrayOf(
            kotlin("package androidx.lifecycle\nabstract class ViewModel").indented(),
            kotlin(
                """
                package kotlinx.coroutines.flow
                interface StateFlow<T> { val value: T }
                interface MutableStateFlow<T> : StateFlow<T>
                fun <T> MutableStateFlow(value: T): MutableStateFlow<T> = TODO()
                """
            ).indented()
        )

    @Test
    fun `공개한 MutableStateFlow 를 잡는다`() {
        lint()
            .files(
                *stubs,
                kotlin(
                    """
                    package test
                    import androidx.lifecycle.ViewModel
                    import kotlinx.coroutines.flow.MutableStateFlow
                    class SampleViewModel : ViewModel() {
                        val count = MutableStateFlow(0)
                    }
                    """
                ).indented()
            ).issues(ViewModelStateDetector.ISSUE)
            .allowMissingSdk()
            .run()
            .expectErrorCount(1)
    }

    @Test
    fun `private 상태와 읽기 전용 공개는 통과한다`() {
        lint()
            .files(
                *stubs,
                kotlin(
                    """
                    package test
                    import androidx.lifecycle.ViewModel
                    import kotlinx.coroutines.flow.MutableStateFlow
                    import kotlinx.coroutines.flow.StateFlow
                    class SampleViewModel : ViewModel() {
                        private val state = MutableStateFlow(0)
                        val count: StateFlow<Int> = state
                    }
                    """
                ).indented()
            ).issues(ViewModelStateDetector.ISSUE)
            .allowMissingSdk()
            .run()
            .expectClean()
    }
}
