package com.academic.lostandfound.domain.user;
import jakarta.validation.constraints.*;
public record RegisterDTO(@NotBlank @Email @Size(max=254) String email, @NotBlank @Size(max=100) String name, @NotBlank @Size(min=8,max=72) String password, @NotBlank @Size(max=30) String phoneString, UserRole role, @NotBlank @Size(max=100) String city) {}
