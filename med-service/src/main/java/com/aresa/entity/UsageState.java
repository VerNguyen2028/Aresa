package com.aresa.entity;

/** CT-MED mục 7. RELEASED và ABORTED đều là trạng thái CUỐI (tombstone). */
public enum UsageState {
    RESERVED,
    COMMITTED,
    ABORTED,
    RELEASED
}
