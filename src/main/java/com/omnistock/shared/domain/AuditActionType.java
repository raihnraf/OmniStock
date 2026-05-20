package com.omnistock.shared.domain;

public enum AuditActionType {
    CREATE,
    UPDATE,
    DELETE,
    STOCK_IN,
    STOCK_OUT,
    TRANSFER,
    ADJUSTMENT,
    OPNAME,
    WASTE,
    PR_CREATE,
    PR_APPROVE,
    PR_REJECT,
    PO_CREATE,
    PO_ISSUE,
    GR_CREATE,
    RECIPE_CREATE,
    RECIPE_UPDATE,
    RECIPE_DELETE,
    LOGIN,
    LOGOUT
}
