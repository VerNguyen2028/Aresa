package com.aresa.entity;

/** Trạng thái generic của OperationLog — khớp OperationResult trong contract (mục 2). */
public enum OperationState {
    PREPARING,
    COMMITTED,
    ABORTED
}
