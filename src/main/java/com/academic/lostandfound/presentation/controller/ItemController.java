package com.academic.lostandfound.presentation.controller;
import java.util.*;
import java.time.LocalDateTime;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.transaction.annotation.Transactional;
import com.academic.lostandfound.domain.model.*;
import com.academic.lostandfound.domain.repository.*;
import com.academic.lostandfound.domain.user.User;
import com.academic.lostandfound.application.service.ItemCategory;
import lombok.RequiredArgsConstructor;
@RestController @RequestMapping("/items") @RequiredArgsConstructor @Transactional
public class ItemController {
    private final ItemRepository items;
    private final LocalRepository locals;
    private final UserRepository users;
    @GetMapping
    public List<ResponseItemDTO> list() { return items.findAll().stream().sorted(Comparator.comparing(Item::getId).reversed()).map(ResponseItemDTO::from).toList(); }
    @GetMapping("/{id}")
    public ResponseItemDTO detail(@PathVariable Long id) { return ResponseItemDTO.from(find(id)); }
    @PostMapping("/create") @ResponseStatus(HttpStatus.CREATED)
    public ResponseItemDTO create(@AuthenticationPrincipal User actor, @RequestBody CreateItemDTO request) {
        if (request.getUserId() != null && !actor.getId().equals(request.getUserId())) throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Você só pode publicar em sua própria conta.");
        Item item = new Item();
        item.setUserId(users.findById(actor.getId()).orElseThrow());
        apply(item, request);
        return ResponseItemDTO.from(items.save(item));
    }
    @PutMapping("/{id}")
    public ResponseItemDTO update(@AuthenticationPrincipal User actor, @PathVariable Long id, @RequestBody CreateItemDTO request) {
        Item item = owned(actor,id);
        if (item.getStatus() == ItemStatus.RECUPERADO) throw new ResponseStatusException(HttpStatus.CONFLICT,"Um item recuperado não pode ser editado.");
        apply(item,request);
        return ResponseItemDTO.from(items.save(item));
    }
    @PatchMapping("/{id}/recover")
    public ResponseItemDTO recover(@AuthenticationPrincipal User actor, @PathVariable Long id) {
        Item item=owned(actor,id); item.setStatus(ItemStatus.RECUPERADO);
        return ResponseItemDTO.from(items.save(item));
    }
    private String toTitleCase(String value) {
        String[] words = value.strip()
            .toLowerCase(java.util.Locale.ROOT)
            .split("\\s+");

        java.util.StringJoiner result = new java.util.StringJoiner(" ");

        for (String word : words) {
            if (!word.isEmpty()) {
                result.add(
                    Character.toUpperCase(word.charAt(0))
                    + word.substring(1)
                );
            }
        }

        return result.toString();
    }
    private Item find(Long id) { return items.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,"Item não encontrado.")); }
    private Item owned(User actor,Long id) { Item item=find(id); if (!actor.getId().equals(item.getUserID().getId())) throw new ResponseStatusException(HttpStatus.FORBIDDEN,"Somente o anunciante pode alterar este item."); return item; }
    private void apply(Item item, CreateItemDTO request) {
        String title = request.getTitle();
        if (title != null) {
            title = toTitleCase(title);
        }
        item.setTitle(Inputs.text(title, "Título", 120));
        // item.setTitle(Inputs.text(request.getTitle(),"Título",120));
        item.setDescription(Inputs.text(request.getDescription(),"Descrição",2000));
        try { item.setCategory(ItemCategory.valueOf(request.getCategory().trim().toUpperCase(Locale.ROOT))); }
        catch (Exception e) { throw new IllegalArgumentException("Categoria inválida."); }
        item.setStatus(parseStatus(request.getStatus()));
        LocalDateTime registeredAt=DateTimeParser.parse(request.getRegisteredAt());
        if(registeredAt==null) throw new IllegalArgumentException("Informe a data do item.");
        item.setRegisteredAt(registeredAt);
        if (request.getLocalId()==null) throw new IllegalArgumentException("Selecione um local.");
        LocalEntity local=locals.findById(request.getLocalId()).orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST,"Local não encontrado."));
        item.setLocalId(local); item.setLocation(local.getName()); item.setImageUrl(Inputs.image(request.getImageUrl()));
    }
    public static ItemStatus parseStatus(String value) {
        return switch(String.valueOf(value).trim().toUpperCase(Locale.ROOT)) {
            case "LOST","PERDIDO" -> ItemStatus.PERDIDO;
            case "FOUND","ENCONTRADO" -> ItemStatus.ENCONTRADO;
            default -> throw new IllegalArgumentException("Escolha perdido ou encontrado. A recuperação deve ser confirmada separadamente.");
        };
    }
}
