package harness.lint

// >>> no-network (new-app.sh --allow-network 이면 이 블록을 지운다)
import com.android.SdkConstants.ANDROID_URI
import com.android.SdkConstants.ATTR_NAME
import com.android.SdkConstants.TAG_USES_PERMISSION
import com.android.tools.lint.client.api.UElementHandler
import com.android.tools.lint.detector.api.Category
import com.android.tools.lint.detector.api.Detector
import com.android.tools.lint.detector.api.Implementation
import com.android.tools.lint.detector.api.Issue
import com.android.tools.lint.detector.api.JavaContext
import com.android.tools.lint.detector.api.Scope
import com.android.tools.lint.detector.api.Severity
import com.android.tools.lint.detector.api.SourceCodeScanner
import com.android.tools.lint.detector.api.XmlContext
import com.android.tools.lint.detector.api.XmlScanner
import org.jetbrains.uast.UElement
import org.jetbrains.uast.UImportStatement
import org.w3c.dom.Element

/** 서버 없음이 이 앱의 결정이다 (docs/PRODUCT.md §2). 네트워크 API import 를 막는다 (JVM 모듈 포함, 소스만 본다). */
class NoNetworkDetector :
    Detector(),
    SourceCodeScanner {
    override fun getApplicableUastTypes(): List<Class<out UElement>> = listOf(UImportStatement::class.java)

    override fun createUastHandler(context: JavaContext): UElementHandler = object : UElementHandler() {
        override fun visitImportStatement(node: UImportStatement) {
            val imported = node.importReference?.asSourceString() ?: return
            if (NETWORK_PACKAGES.none { imported == it || imported.startsWith("$it.") }) return
            context.report(
                ISSUE,
                node,
                context.getLocation(node),
                "네트워크 API(`$imported`)는 쓰지 않습니다 (docs/PRODUCT.md §2)."
            )
        }
    }

    companion object {
        private val NETWORK_PACKAGES =
            listOf("java.net", "javax.net", "android.net.http", "okhttp3", "retrofit2", "io.ktor", "com.android.volley")

        val ISSUE: Issue =
            Issue.create(
                id = "NoNetwork",
                briefDescription = "네트워크 API 사용",
                explanation = "서버 없음이 이 앱의 결정이다. 네트워크 코드는 사전 합의 후 데이터 레이어에 별도 모듈로 추가한다.",
                category = Category.CORRECTNESS,
                severity = Severity.ERROR,
                implementation = Implementation(NoNetworkDetector::class.java, Scope.JAVA_FILE_SCOPE)
            )
    }
}

/** 매니페스트의 INTERNET 권한을 막는다. */
class NoNetworkPermissionDetector :
    Detector(),
    XmlScanner {
    override fun getApplicableElements(): Collection<String> = listOf(TAG_USES_PERMISSION)

    override fun visitElement(context: XmlContext, element: Element) {
        if (element.getAttributeNS(ANDROID_URI, ATTR_NAME) != "android.permission.INTERNET") return
        context.report(ISSUE, element, context.getLocation(element), "INTERNET 권한을 요청하지 않습니다 (docs/PRODUCT.md §2).")
    }

    companion object {
        val ISSUE: Issue =
            Issue.create(
                id = "NoNetworkPermission",
                briefDescription = "INTERNET 권한 요청",
                explanation = "서버 없음이 이 앱의 결정이다. 매니페스트에 INTERNET 권한을 넣지 않는다.",
                category = Category.CORRECTNESS,
                severity = Severity.ERROR,
                implementation = Implementation(NoNetworkPermissionDetector::class.java, Scope.MANIFEST_SCOPE)
            )
    }
}
// <<< no-network
