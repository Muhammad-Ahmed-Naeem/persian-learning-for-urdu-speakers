package com.persianlearning.contract;

import com.persianlearning.business.exception.BusinessException;

public class ConcurrencyConflictException extends BusinessException {

    private static final long serialVersionUID = 1L;

    private final String entityType;
    private final String entityId;
    private final int expectedVersion;
    private final int actualVersion;

    public ConcurrencyConflictException(String message) {
        this(null, null, null, -1, -1, message);
    }

    public ConcurrencyConflictException(String field, String message) {
        this(field, null, null, -1, -1, message);
    }

    public ConcurrencyConflictException(String field, String entityType, String entityId,
                                        int expectedVersion, int actualVersion, String message) {
        super(field, message);
        this.entityType = entityType;
        this.entityId = entityId;
        this.expectedVersion = expectedVersion;
        this.actualVersion = actualVersion;
    }

    public String getEntityType() {
        return entityType;
    }

    public String getEntityId() {
        return entityId;
    }

    public int getExpectedVersion() {
        return expectedVersion;
    }

    public int getActualVersion() {
        return actualVersion;
    }
}
