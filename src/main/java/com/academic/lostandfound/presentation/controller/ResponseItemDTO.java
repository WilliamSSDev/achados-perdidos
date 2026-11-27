package com.academic.lostandfound.presentation.controller;
import com.academic.lostandfound.domain.model.Item;
public record ResponseItemDTO(Long id, String title, String description, String category, String status, String registeredAt, String location, String imageUrl, Long localId, ProfileDTO user) {
    public static ResponseItemDTO from(Item item) { return new ResponseItemDTO(item.getId(), item.getTitle(), item.getDescription(), item.getCategory().name(), item.getStatus().name(), item.getRegisteredAt() == null ? null : item.getRegisteredAt().toString(), item.getLocation(), item.getImageUrl(), item.getLocalId().getId(), ProfileDTO.from(item.getUserID())); }
}
