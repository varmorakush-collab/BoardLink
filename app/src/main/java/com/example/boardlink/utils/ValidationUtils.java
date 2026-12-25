package com.example.boardlink.utils;

import android.util.Patterns;

public class ValidationUtils {

    public static boolean isEmpty(String text) {
        return text == null || text.trim().isEmpty();
    }

    public static boolean isValidEmail(String email) {
        return !isEmpty(email) && Patterns.EMAIL_ADDRESS.matcher(email).matches();
    }

    public static boolean isValidPassword(String password) {
        return !isEmpty(password) && password.length() >= 6;
    }

    public static boolean isPasswordMatch(String password, String confirmPassword) {
        return isValidPassword(password) && password.equals(confirmPassword);
    }

    public static boolean isValidPhone(String phone) {
        return !isEmpty(phone) && Patterns.PHONE.matcher(phone).matches();
    }
}