package com.incentivepay.api.registration;

public class UsernameOrEmailTakenException extends RuntimeException {

    public UsernameOrEmailTakenException(String username) {
        super("Username or email already in use: " + username);
    }
}
