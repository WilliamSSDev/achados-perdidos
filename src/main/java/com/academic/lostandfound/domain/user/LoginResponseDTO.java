package com.academic.lostandfound.domain.user;

import com.academic.lostandfound.domain.model.City;

/**
 * LoginResponseDTO
 */
public record LoginResponseDTO(String token, Long userId, String name, String email, City city, String avatarUrl) {

}
