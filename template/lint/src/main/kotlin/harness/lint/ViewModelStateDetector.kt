package harness.lint

import com.android.tools.lint.detector.api.Category
import com.android.tools.lint.detector.api.Detector
import com.android.tools.lint.detector.api.Implementation
import com.android.tools.lint.detector.api.Issue
import com.android.tools.lint.detector.api.JavaContext
import com.android.tools.lint.detector.api.Scope
import com.android.tools.lint.detector.api.Severity
import com.android.tools.lint.detector.api.SourceCodeScanner
import org.jetbrains.kotlin.lexer.KtTokens
import org.jetbrains.kotlin.psi.KtProperty
import org.jetbrains.uast.UClass

/** 단방향 흐름: ViewModel 은 바꿀 수 있는 상태를 밖에 내놓지 않는다. 화면은 읽기 전용 상태를 받고 이벤트 함수만 부른다. */
class ViewModelStateDetector :
    Detector(),
    SourceCodeScanner {
    override fun applicableSuperClasses(): List<String> = listOf("androidx.lifecycle.ViewModel")

    override fun visitClass(context: JavaContext, declaration: UClass) {
        declaration.fields.forEach { field ->
            val property = field.sourcePsi as? KtProperty ?: return@forEach
            if (property.hasModifier(KtTokens.PRIVATE_KEYWORD)) return@forEach
            val type = field.type.canonicalText
            if (MUTABLE_TYPES.none { type.startsWith(it) }) return@forEach
            context.report(
                ISSUE,
                property,
                context.getLocation(property.nameIdentifier ?: property),
                "바꿀 수 있는 상태(`${type.substringBefore('<').substringAfterLast('.')}`)를 private 으로 두고 " +
                    "읽기 전용 타입(`StateFlow` 등)으로 내놓으세요."
            )
        }
    }

    companion object {
        private val MUTABLE_TYPES =
            listOf(
                "kotlinx.coroutines.flow.MutableStateFlow",
                "kotlinx.coroutines.flow.MutableSharedFlow",
                "androidx.compose.runtime.MutableState",
                "androidx.lifecycle.MutableLiveData"
            )

        val ISSUE: Issue =
            Issue.create(
                id = "ExposedMutableViewModelState",
                briefDescription = "ViewModel 이 바꿀 수 있는 상태를 공개함",
                explanation =
                    "UI 상태는 ViewModel 안에서만 바꾼다. MutableStateFlow·MutableState 같은 상태는 private 으로 두고, " +
                        "화면에는 StateFlow 같은 읽기 전용 타입으로 내놓는다. 화면의 사용자 동작은 ViewModel 의 이벤트 함수로 전달한다.",
                category = Category.CORRECTNESS,
                severity = Severity.ERROR,
                implementation = Implementation(ViewModelStateDetector::class.java, Scope.JAVA_FILE_SCOPE)
            )
    }
}
