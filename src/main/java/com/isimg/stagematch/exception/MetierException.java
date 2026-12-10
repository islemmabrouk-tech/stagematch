package com.isimg.stagematch.exception;
public abstract class MetierException extends RuntimeException {

    private final String code;
    private static final long serialVersionUID = 1L;

    protected MetierException(String code, String message) {
        super(message);
        this.code = code;
    }

    public String getCode() {
        return code;
    }
}