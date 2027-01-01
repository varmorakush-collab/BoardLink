package com.example.boardlink.utils;

import android.util.Patterns;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class ValidationUtils {

    public static final String[] ALLOWED_PROTOCOLS = {
            "Wi-Fi", "BLE", "UART", "USB", "SPI", "I2C", "Ethernet", "LoRa", "Zigbee", "CAN", "MQTT"
    };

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

    public static boolean isValidProtocol(String protocol) {
        if (isEmpty(protocol)) {
            return false;
        }
        String trimmed = protocol.trim();
        for (String allowed : ALLOWED_PROTOCOLS) {
            if (allowed.equalsIgnoreCase(trimmed)
                    || ("Wi-Fi".equals(allowed) && "wifi".equalsIgnoreCase(trimmed))) {
                return true;
            }
        }
        return false;
    }

    public static String formatTimestamp(long millis) {
        if (millis <= 0) {
            return "N/A";
        }
        SimpleDateFormat sdf = new SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault());
        return sdf.format(new Date(millis));
    }
}
