package com.academic.lostandfound.domain.user;
import com.academic.lostandfound.domain.model.City;
import jakarta.validation.constraints.*;
public record RegisterDTO(@NotBlank @Email @Size(max=254) String email, @NotBlank @Size(max=100) String name, @NotBlank @Size(min=8,max=72) String password, @NotBlank @Pattern(regexp=PhoneNumber.MOBILE_PATTERN, message=PhoneNumber.MESSAGE) String phoneString, UserRole role, @NotNull City city) {
    public RegisterDTO {
        phoneString = PhoneNumber.normalize(phoneString);
    }
}
