package com.academic.lostandfound.presentation.controller;

public record LocalRequestDTO(
    String name,
    String address,
    Double latitude,
    Double longitude
) {
}
