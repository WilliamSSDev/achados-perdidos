package com.academic.lostandfound.domain.user;

public final class PhoneNumber {
    private PhoneNumber() {}

    // Two-digit Brazilian DDD followed by a nine-digit mobile number.
    public static final String MOBILE_PATTERN = "(?:1[1-9]|2[12478]|3[1-578]|4[1-9]|5[1345]|6[1-9]|7[134579]|8[1-9]|9[1-9])9[0-9]{8}";
    public static final String MESSAGE = "Informe um celular com DDD no formato (11) 99999-9999.";

    public static String normalize(String value) {
        if (value == null) return null;
        String phone = value.trim();
        if (phone.matches("\\([0-9]{2}\\) [0-9]{5}-[0-9]{4}")) {
            return phone.replaceAll("[^0-9]", "");
        }
        return phone;
    }
}
