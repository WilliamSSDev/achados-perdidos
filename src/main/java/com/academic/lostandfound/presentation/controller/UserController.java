package com.academic.lostandfound.presentation.controller;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import com.academic.lostandfound.domain.repository.UserRepository;
import com.academic.lostandfound.domain.user.User;
import lombok.RequiredArgsConstructor;
@RestController @RequestMapping("/users") @RequiredArgsConstructor @Transactional
public class UserController {
    private final UserRepository users;
    public record AccountDTO(Long id,String name,String email,String city,String avatarUrl) {
        static AccountDTO from(User u) { return new AccountDTO(u.getId(),u.getName(),u.getEmail(),u.getCity(),u.getAvatarUrl()); }
    }
    public record UpdateProfile(String name,String city,String avatarUrl) {}
    @GetMapping("/me") public AccountDTO me(@AuthenticationPrincipal User actor) { return AccountDTO.from(users.findById(actor.getId()).orElseThrow()); }
    @GetMapping("/{id}") public ProfileDTO profile(@PathVariable Long id) { return ProfileDTO.from(users.findById(id).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Perfil não encontrado."))); }
    @PutMapping("/me") public AccountDTO update(@AuthenticationPrincipal User actor,@RequestBody UpdateProfile request) {
        User u=users.findById(actor.getId()).orElseThrow();
        u.setName(Inputs.text(request.name(),"Nome",100)); u.setCity(Inputs.text(request.city(),"Cidade",100)); u.setAvatarUrl(Inputs.image(request.avatarUrl()));
        return AccountDTO.from(users.save(u));
    }
}
