package com.campus.courseqa.user;

/** Shared password rule: 8–72 characters, at least one lowercase, uppercase, digit and special character. */
public final class PasswordPolicy {

    public static final String REGEX = "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)(?=.*[^A-Za-z0-9]).{8,72}$";

    public static final String MESSAGE =
            "Password must be 8-72 characters and include an uppercase letter, a lowercase letter, a digit and a special character";

    private PasswordPolicy() {
    }
}
