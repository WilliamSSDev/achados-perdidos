package com.academic.lostandfound.presentation.controller;


import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.academic.lostandfound.application.service.ItemCategory;
import com.academic.lostandfound.application.service.ItemService;
import com.academic.lostandfound.domain.model.Item;
import com.academic.lostandfound.domain.model.ItemStatus;
import com.academic.lostandfound.domain.model.LocalEntity;
import com.academic.lostandfound.domain.repository.LocalRepository;
import com.academic.lostandfound.domain.repository.UserRepository;
import com.academic.lostandfound.domain.user.User;

@RestController
@RequestMapping("/items")
public class ItemController {

    @Autowired 
    private ItemService itemService;

    @Autowired 
    private UserRepository userRepository;

    @Autowired 
    private LocalRepository localRepository;

    @GetMapping 
    public ResponseEntity<List<ResponseItemDTO>> getAllItems() {

        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();

        User loggedUser = (User) authentication.getPrincipal();

        Long loggedUserId = loggedUser.getId();

        User userEntity = userRepository.findById(loggedUserId)
            .orElseThrow(() -> new RuntimeException("Usuário não encontrado"));

        List<Item> items = userEntity.getItems();

        List<ResponseItemDTO> response = items.stream()
        .map(item -> new ResponseItemDTO(
            item.getId(),
            item.getTitle(),
            item.getDescription(),
            item.getCategory().name(),
            item.getStatus().name(),
            item.getRegisteredAt() != null
                ? item.getRegisteredAt().toString()
                : null,
            item.getLocation(),
            item.getImageUrl()
        ))
        .toList();

        return ResponseEntity.ok(response);

    }
    @PostMapping("/create")
    public ResponseEntity<?> createItem(@RequestBody CreateItemDTO item) {

        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        User loggedUser = (User) authentication.getPrincipal();
        Long loggedUserId = loggedUser.getId();
        boolean isAdmin = loggedUser.getAuthorities().stream().anyMatch(authority -> authority.getAuthority().equals("ROLE_ADMIN"));

        if (!item.getUserId().equals(loggedUserId) && !isAdmin) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body("You can't create an item for another user.");
        }

        User user = userRepository.findById(item.getUserId()).orElseThrow(() -> new RuntimeException("Usuário não encontrado"));

        LocalEntity local = localRepository.findById(item.getLocalId()).orElseThrow(() -> new RuntimeException("Local não encontrado"));

        final LocalDateTime registeredAt;
        try {
            registeredAt = parseRegisteredAt(item.getRegisteredAt());
        } catch (IllegalArgumentException exception) {
            return ResponseEntity.badRequest().body(exception.getMessage());
        }

        final ItemCategory category;
        try {
            category = parseCategory(item.getCategory());
        } catch (IllegalArgumentException exception) {
            return ResponseEntity.badRequest().body(exception.getMessage());
        }

        final ItemStatus status;
        try {
            status = parseStatus(item.getStatus());
        } catch (IllegalArgumentException exception) {
            return ResponseEntity.badRequest().body(exception.getMessage());
        }

        var createdItem = itemService.createItem(
                item.getTitle(),
                item.getDescription(),
                category,
                status,
                registeredAt,
                local.getName(),
                item.getImageUrl(),
                user,
                local
        );

        var responseItemDTO = new ResponseItemDTO(
            createdItem.getId(),
            createdItem.getTitle(),
            createdItem.getDescription(),
            createdItem.getCategory().name(),
            createdItem.getStatus().name(),
            createdItem.getRegisteredAt() != null ? createdItem.getRegisteredAt().toString() : null,
            createdItem.getLocation(),
            createdItem.getImageUrl()
        );

        return ResponseEntity.ok().body(responseItemDTO);

    }

    private ItemCategory parseCategory(String category) {
        try {
            return ItemCategory.valueOf(category.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException | NullPointerException exception) {
            throw new IllegalArgumentException("Categoria de item inválida: " + category, exception);
        }
    }

    private LocalDateTime parseRegisteredAt(String registeredAt) {
        try {
            return DateTimeParser.parse(registeredAt);
        } catch (IllegalArgumentException exception) {
            throw new IllegalArgumentException("Data do item inválida: " + exception.getMessage(), exception);
        }
    }

    private ItemStatus parseStatus(String status) {
        if (status == null) {
            throw new IllegalArgumentException("Status de item inválido: null");
        }

        return switch (status.trim().toUpperCase(Locale.ROOT)) {
            case "LOST", "PERDIDO" -> ItemStatus.PERDIDO;
            case "FOUND", "RECUPERADO", "ENCONTRADO" -> ItemStatus.RECUPERADO;
            default -> throw new IllegalArgumentException("Status de item inválido: " + status);
        };
    }

    @DeleteMapping("/delete-item")
    public ResponseEntity<Object> delete_item(@RequestParam Long id){

        // Find item by its ID
        Optional<Item> item = itemService.findItemByID(id);

        if (item.isEmpty()) {
            return ResponseEntity.ok("Item doesnt exist!!");
        }

        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();

        User loggedUser = (User) authentication.getPrincipal();

       Long loggedUserId = loggedUser.getId();

       System.out.printf("Logged user %s", loggedUserId);

        // Owner of the item
        Long itemOwnerId = item.get().getUserID().getId();

        if (loggedUserId.equals(itemOwnerId)) {
            itemService.deleteItem(id);

            return ResponseEntity.ok("Item has been deleted from database.");
        }
        System.out.printf("ITEM OWNER ID %s", itemOwnerId);
        return ResponseEntity.status(HttpStatus.FORBIDDEN)
                .body("You don't have permission to delete this item.");

    }

}