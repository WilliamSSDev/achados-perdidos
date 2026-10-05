package com.academic.lostandfound.presentation.controller;

public record LocalDTO(
    Long id,
    String name,
    String address,
    Double latitude,
    Double longitude
) {
}
