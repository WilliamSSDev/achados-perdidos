package com.academic.lostandfound.domain.user;

/**
 * LoginResponseDTO
 */
public record LoginResponseDTO(String token, Long userId, String name, String email, String city, String avatarUrl) {

}
