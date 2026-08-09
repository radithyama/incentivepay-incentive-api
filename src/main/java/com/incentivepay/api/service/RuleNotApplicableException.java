package com.incentivepay.api.service;

public class RuleNotApplicableException extends RuntimeException {

    public RuleNotApplicableException(String message) {
        super(message);
    }
}
