package com.academic.lostandfound.domain.user;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import com.academic.lostandfound.domain.model.City;
import jakarta.validation.Validation;

class RegisterPhoneTest {
    private RegisterDTO registration(String phone) {
        return new RegisterDTO("person@example.com", "Person", "Password123!", phone, UserRole.USER, City.SAO_PAULO);
    }

    @Test
    void formattedAndUnformattedPhonesHaveTheSameStoredAndLookupValue() {
        assertEquals("11987654321", registration(" (11) 98765-4321 ").phoneString());
        assertEquals(registration("11987654321").phoneString(), registration("(11) 98765-4321").phoneString());
    }

    @Test
    void registrationRequiresAValidDddAndExactlyNineMobileDigits() {
        try (var factory = Validation.buildDefaultValidatorFactory()) {
            var validator = factory.getValidator();
            for (String phone : new String[]{"11987654321", "(21) 91234-5678", "(55) 99999-9999"}) {
                assertTrue(validator.validate(registration(phone)).isEmpty(), phone);
            }
            for (String phone : new String[]{"", "987654321", "1198765432", "119876543210", "00987654321",
                    "20987654321", "11887654321", "+55 11 98765-4321", "abc11987654321", "(11 98765-4321"}) {
                assertFalse(validator.validate(registration(phone)).isEmpty(), phone);
            }
            assertFalse(validator.validate(registration(null)).isEmpty());
        }
    }
}
