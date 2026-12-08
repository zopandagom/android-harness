package harness.lint

// >>> no-network (new-app.sh --allow-network 이면 이 블록을 지운다)
import com.android.tools.lint.checks.infrastructure.LintDetectorTest.kotlin
import com.android.tools.lint.checks.infrastructure.LintDetectorTest.manifest
import com.android.tools.lint.checks.infrastructure.TestLintTask.lint
import org.junit.Test

class NoNetworkDetectorTest {
    @Test
    fun `네트워크 API import 를 잡는다`() {
        lint()
            .files(
                kotlin(
                    """
                    package test
                    import java.net.HttpURLConnection
                    class Sample
                    """
                ).indented()
            ).issues(NoNetworkDetector.ISSUE)
            .allowMissingSdk()
            .allowCompilationErrors()
            .run()
            .expectErrorCount(1)
    }

    @Test
    fun `INTERNET 권한을 잡는다`() {
        lint()
            .files(
                manifest(
                    """
                    <manifest xmlns:android="http://schemas.android.com/apk/res/android">
                        <uses-permission android:name="android.permission.INTERNET" />
                    </manifest>
                    """
                ).indented()
            ).issues(NoNetworkPermissionDetector.ISSUE)
            .allowMissingSdk()
            .run()
            .expectErrorCount(1)
    }
}
// <<< no-network
