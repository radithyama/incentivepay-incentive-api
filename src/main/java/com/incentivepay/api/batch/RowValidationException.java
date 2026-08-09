package com.incentivepay.api.batch;

/** A structurally bad CSV row (missing field, unparseable amount/UUID) - skippable, not job-fatal. */
public class RowValidationException extends RuntimeException {

    private final String externalEventId;

    public RowValidationException(String externalEventId, String message) {
        super(message);
        this.externalEventId = externalEventId;
    }

    public String getExternalEventId() {
        return externalEventId;
    }
}
