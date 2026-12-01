
package com.academic.lostandfound.presentation.controller;

import java.util.*;
import java.time.LocalDateTime;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import com.academic.lostandfound.domain.model.*;
import com.academic.lostandfound.domain.repository.*;
import com.academic.lostandfound.domain.user.User;
import com.academic.lostandfound.application.service.ItemCategory;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/items")
@RequiredArgsConstructor
@Transactional
public class ItemController {

    private final ItemRepository items;
    private final LocalRepository locals;
    private final UserRepository users;

    // Lista todos os itens
    @GetMapping
    public List<ResponseItemDTO> list() {

        return items.findAllByDeletedFalse().stream()
            .sorted(Comparator.comparing(Item::getId).reversed())
            .map(ResponseItemDTO::from)
            .toList();
    }

    // Busca um item pelo ID
    @GetMapping("/{id}")
    public ResponseItemDTO detail(@PathVariable Long id) {
        return ResponseItemDTO.from(find(id));
    }

    // Cria um novo item
    @PostMapping("/create")
    @ResponseStatus(HttpStatus.CREATED)
    public ResponseItemDTO create(
        @AuthenticationPrincipal User actor,
        @RequestBody CreateItemDTO request
    ) {

        if (request.getUserId() != null
            && !actor.getId().equals(request.getUserId())) {

            throw new ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "Você só pode publicar em sua própria conta."
            );
        }

        Item item = new Item();

        item.setUserId(users.findById(actor.getId()).orElseThrow());

        apply(item, request);

        return ResponseItemDTO.from(items.save(item));
    }

    // Atualiza um item existente
    @PutMapping("/{id}")
    public ResponseItemDTO update(
        @AuthenticationPrincipal User actor,
        @PathVariable Long id,
        @RequestBody CreateItemDTO request
    ) {

        Item item = owned(actor, id);

        if (item.getStatus() == ItemStatus.RECUPERADO) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Um item recuperado não pode ser editado."
            );
        }

        apply(item, request);

        return ResponseItemDTO.from(items.save(item));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@AuthenticationPrincipal User actor, @PathVariable Long id)
    {
        Item item = owned(actor, id);
        item.delete();
        System.out.printf("Item %s foi deletado!", actor.getId());
    }

    // Marca um item como recuperado
    @PatchMapping("/{id}/recover")
    public ResponseItemDTO recover(
        @AuthenticationPrincipal User actor,
        @PathVariable Long id
    ) {

        Item item = owned(actor, id);

        item.setStatus(ItemStatus.RECUPERADO);

        return ResponseItemDTO.from(items.save(item));
    }

    // Transforma um texto em formato de título
    private String toTitleCase(String value) {

        String[] words = value.strip()
            .toLowerCase(Locale.ROOT)
            .split("\\s+");

        StringJoiner result = new StringJoiner(" ");

        for (String word : words) {

            if (!word.isEmpty()) {
                String formattedWord =
                    Character.toUpperCase(word.charAt(0))
                    + word.substring(1);

                result.add(formattedWord);
            }
        }

        return result.toString();
    }

    // Procura um item pelo ID
    private Item find(Long id) {

        return items.findById(id)
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Item não encontrado."
            ));
    }

    // Verifica se o usuário é dono do item
    private Item owned(User actor, Long id) {

        Item item = find(id);

        if (!actor.getId().equals(item.getUserID().getId())) {
            throw new ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "Somente o anunciante pode alterar este item."
            );
        }

        return item;
    }

    // Preenche os dados do item
    private void apply(Item item, CreateItemDTO request) {

        String title = toTitleCase(request.getTitle());

        item.setTitle(Inputs.text(title, "Título", 120));

        item.setDescription(
            Inputs.text(request.getDescription(), "Descrição", 2000)
        );

        item.setCategory(parseCategory(request.getCategory()));

        item.setStatus(parseStatus(request.getStatus()));

        LocalDateTime registeredAt =
            DateTimeParser.parse(request.getRegisteredAt());

        if (registeredAt == null) {
            throw new IllegalArgumentException("Informe a data do item.");
        }

        item.setRegisteredAt(registeredAt);

        if (request.getLocalId() == null) {
            throw new IllegalArgumentException("Selecione um local.");
        }

        LocalEntity local = locals.findById(request.getLocalId())
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Local não encontrado."
            ));

        item.setLocalId(local);
        item.setLocation(local.getName());

        item.setImageUrl(Inputs.image(request.getImageUrl()));
    }

    // Converte a categoria recebida em enum
    private ItemCategory parseCategory(String category) {

        try {
            return ItemCategory.valueOf(
                category.trim().toUpperCase(Locale.ROOT)
            );

        } catch (Exception e) {
            throw new IllegalArgumentException("Categoria inválida.");
        }
    }

    // Converte o status recebido em enum
    public static ItemStatus parseStatus(String value) {

        return switch (String.valueOf(value).trim().toUpperCase(Locale.ROOT)) {

            case "LOST", "PERDIDO" -> ItemStatus.PERDIDO;

            case "FOUND", "ENCONTRADO" -> ItemStatus.ENCONTRADO;

            default -> throw new IllegalArgumentException(
                "Escolha perdido ou encontrado. A recuperação deve ser confirmada separadamente."
            );
        };
    }
}
