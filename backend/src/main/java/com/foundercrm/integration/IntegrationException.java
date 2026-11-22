package com.foundercrm.integration;

public class IntegrationException extends RuntimeException {

    private final int status;
    private final boolean unauthorized;

    public IntegrationException(int status, boolean unauthorized, String message) {
        super(message);
        this.status = status;
        this.unauthorized = unauthorized;
    }

    public int getStatus() {
        return status;
    }

    public boolean isUnauthorized() {
        return unauthorized;
    }
}
