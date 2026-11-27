package com.persianlearning.dal.exception;

public class DuplicateAlternativeCompletionException extends DataAccessException {

    private static final long serialVersionUID = 1L;

    public DuplicateAlternativeCompletionException(Throwable cause) {
        super("Duplicate accepted sentence completion.", cause);
    }
}
