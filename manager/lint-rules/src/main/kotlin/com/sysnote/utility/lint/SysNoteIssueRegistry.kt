package com.sysnote.utility.lint

import com.android.tools.lint.client.api.IssueRegistry
import com.android.tools.lint.client.api.Vendor
import com.android.tools.lint.detector.api.CURRENT_API

class SysNoteIssueRegistry : IssueRegistry() {
    override val issues = listOf(
        SegmentedColumnScopeConditionDetector.ISSUE,
        DirectHorizontalPagerDetector.ISSUE,
        WearBoundaryDetector.ISSUE,
    )

    override val api = CURRENT_API
    override val vendor = Vendor(
        vendorName = "SysNote",
        identifier = "com.sysnote.utility.lint",
        feedbackUrl = "https://github.com/Rightcod/SysNote/issues",
    )
}
