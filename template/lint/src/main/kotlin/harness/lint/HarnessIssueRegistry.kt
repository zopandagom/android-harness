package harness.lint

import com.android.tools.lint.client.api.IssueRegistry
import com.android.tools.lint.client.api.Vendor
import com.android.tools.lint.detector.api.CURRENT_API
import com.android.tools.lint.detector.api.Issue

/** 이 앱의 아키텍처 규칙 (docs/harness/CONVENTIONS.md §1). 규칙을 추가하면 issues 에도 넣는다. */
class HarnessIssueRegistry : IssueRegistry() {
    override val issues: List<Issue> =
        buildList {
            add(ViewModelStateDetector.ISSUE)
            // >>> no-network
            add(NoNetworkDetector.ISSUE)
            add(NoNetworkPermissionDetector.ISSUE)
            // <<< no-network
        }

    override val api: Int = CURRENT_API

    override val vendor: Vendor = Vendor(vendorName = "harness")
}
