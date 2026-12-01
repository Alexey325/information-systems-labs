package com.example.informationsystemslab1.exception.custom;

public class InvalidRolePromotionException extends RuntimeException {

    public InvalidRolePromotionException() {
        super("The requested role must be a promotion to TEACHER or ADMIN");
    }
}
