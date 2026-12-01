package com.academic.lostandfound.presentation.controller;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import com.academic.lostandfound.domain.model.City;
import com.academic.lostandfound.domain.repository.UserRepository;
import com.academic.lostandfound.domain.user.User;
import lombok.RequiredArgsConstructor;
@RestController
@RequestMapping("/users")
@RequiredArgsConstructor
@Transactional
public class UserController {

    private final UserRepository users;

    public record AccountDTO(
            Long id,
            String name,
            String email,
            City city,
            String avatarUrl
    ) {
        static AccountDTO from(User user) {
            return new AccountDTO(
                    user.getId(),
                    user.getName(),
                    user.getEmail(),
                    user.getCity(),
                    user.getAvatarUrl()
            );
        }
    }

    public record UpdateProfile(
            String name,
            City city,
            String avatarUrl
    ) {}

    @GetMapping("/me")
    public AccountDTO me(@AuthenticationPrincipal User actor) {
        User user = users.findById(actor.getId())
                .orElseThrow();

        return AccountDTO.from(user);
    }

    @GetMapping("/{id}")
    public ProfileDTO profile(@PathVariable Long id) {
        User user = users.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Perfil não encontrado."
                ));

        return ProfileDTO.from(user);
    }

    @PutMapping("/me")
    public AccountDTO update(
            @AuthenticationPrincipal User actor,
            @RequestBody UpdateProfile request
    ) {
        User user = users.findById(actor.getId())
                .orElseThrow();

        user.setName(Inputs.text(request.name(), "Nome", 100));

        user.setCity(request.city());

        user.setAvatarUrl(Inputs.image(request.avatarUrl()));

        return AccountDTO.from(users.save(user));
    }
}
