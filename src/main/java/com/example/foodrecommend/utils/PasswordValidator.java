package com.example.foodrecommend.utils;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

public class PasswordValidator {

    private static final Pattern UPPERCASE_PATTERN = Pattern.compile("[A-Z]");
    private static final Pattern LOWERCASE_PATTERN = Pattern.compile("[a-z]");
    private static final Pattern DIGIT_PATTERN = Pattern.compile("[0-9]");
    private static final Pattern SPECIAL_CHAR_PATTERN = Pattern.compile("[!@#$%^&*()_+\\-=\\[\\]{};':\"\\\\|,.<>/?]");
    private static final Pattern COMMON_PASSWORDS = Pattern.compile("^(password|123456|qwerty|abc123|monkey|1234567|letmein|trustno1|dragon|baseball|iloveyou|master|sunshine|ashley|bailey|shadow|123123|654321|superman|qazwsx|michael|football|password1|password123)$", Pattern.CASE_INSENSITIVE);

    private static final int MIN_LENGTH = 8;
    private static final int MAX_LENGTH = 64;

    public static List<String> validate(String password) {
        List<String> errors = new ArrayList<>();

        if (password == null || password.isEmpty()) {
            errors.add("密码不能为空");
            return errors;
        }

        if (password.length() < MIN_LENGTH) {
            errors.add("密码长度至少为8个字符");
        }

        if (password.length() > MAX_LENGTH) {
            errors.add("密码长度不能超过64个字符");
        }

        if (!UPPERCASE_PATTERN.matcher(password).find()) {
            errors.add("密码必须包含至少一个大写字母");
        }

        if (!LOWERCASE_PATTERN.matcher(password).find()) {
            errors.add("密码必须包含至少一个小写字母");
        }

        if (!DIGIT_PATTERN.matcher(password).find()) {
            errors.add("密码必须包含至少一个数字");
        }

        if (!SPECIAL_CHAR_PATTERN.matcher(password).find()) {
            errors.add("密码必须包含至少一个特殊字符（如!@#$%^&*）");
        }

        if (COMMON_PASSWORDS.matcher(password).matches()) {
            errors.add("密码过于简单，请使用更复杂的密码");
        }

        if (containsSequentialChars(password)) {
            errors.add("密码不能包含连续字符（如1234、abcd）");
        }

        if (containsRepeatingChars(password)) {
            errors.add("密码不能包含超过3个连续重复字符");
        }

        return errors;
    }

    public static boolean isValid(String password) {
        return validate(password).isEmpty();
    }

    public static String getStrength(String password) {
        if (password == null || password.length() < MIN_LENGTH) {
            return "弱";
        }

        int score = 0;
        if (password.length() >= 8) score++;
        if (password.length() >= 12) score++;
        if (UPPERCASE_PATTERN.matcher(password).find()) score++;
        if (LOWERCASE_PATTERN.matcher(password).find()) score++;
        if (DIGIT_PATTERN.matcher(password).find()) score++;
        if (SPECIAL_CHAR_PATTERN.matcher(password).find()) score++;
        if (!COMMON_PASSWORDS.matcher(password).matches()) score++;
        if (!containsSequentialChars(password)) score++;
        if (!containsRepeatingChars(password)) score++;

        if (score >= 8) return "强";
        if (score >= 5) return "中";
        return "弱";
    }

    private static boolean containsSequentialChars(String password) {
        for (int i = 0; i < password.length() - 2; i++) {
            char c1 = password.charAt(i);
            char c2 = password.charAt(i + 1);
            char c3 = password.charAt(i + 2);

            if (Character.isDigit(c1) && Character.isDigit(c2) && Character.isDigit(c3)) {
                if ((c2 == c1 + 1 && c3 == c2 + 1) || (c2 == c1 - 1 && c3 == c2 - 1)) {
                    return true;
                }
            }

            if (Character.isLetter(c1) && Character.isLetter(c2) && Character.isLetter(c3)) {
                char l1 = Character.toLowerCase(c1);
                char l2 = Character.toLowerCase(c2);
                char l3 = Character.toLowerCase(c3);
                if ((l2 == l1 + 1 && l3 == l2 + 1) || (l2 == l1 - 1 && l3 == l2 - 1)) {
                    return true;
                }
            }
        }
        return false;
    }

    private static boolean containsRepeatingChars(String password) {
        int count = 1;
        for (int i = 1; i < password.length(); i++) {
            if (password.charAt(i) == password.charAt(i - 1)) {
                count++;
                if (count >= 4) {
                    return true;
                }
            } else {
                count = 1;
            }
        }
        return false;
    }
}