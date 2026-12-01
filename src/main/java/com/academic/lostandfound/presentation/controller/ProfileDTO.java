package com.academic.lostandfound.presentation.controller;
import com.academic.lostandfound.domain.model.City;
import com.academic.lostandfound.domain.user.User;
public record ProfileDTO(Long id, String name, City city, String avatarUrl) {
    public static ProfileDTO from(User user) { return new ProfileDTO(user.getId(), user.getName(), user.getCity(), user.getAvatarUrl()); }
}
