
package com.academic.lostandfound.presentation.controller;

import java.time.LocalDateTime;
import java.util.*;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import com.academic.lostandfound.domain.repository.*;
import com.academic.lostandfound.domain.model.*;
import com.academic.lostandfound.domain.user.User;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/messages")
@RequiredArgsConstructor
@Transactional
public class MessageController {

    private final MessageRepository messages;
    private final ItemRepository items;
    private final UserRepository users;

    // Dados recebidos ao enviar uma mensagem
    public record SendMessage(Long itemId, Long recipientId, String content) {}

    // Dados enviados para o frontend
    public record MessageDTO(
        Long id,
        Long senderId,
        Long recipientId,
        String content,
        LocalDateTime createdAt,
        boolean read
    ) {
        static MessageDTO from(ChatMessage message) {
            return new MessageDTO(
                message.getId(),
                message.getSender().getId(),
                message.getRecipient().getId(),
                message.getContent(),
                message.getCreatedAt(),
                message.getReadAt() != null
            );
        }
    }

    // Resumo de cada conversa
    public record ThreadDTO(
        Long itemId,
        String itemTitle,
        ProfileDTO peer,
        String lastMessage,
        LocalDateTime createdAt,
        long unread
    ) {}

    // Lista as conversas do usuário
    @GetMapping("/inbox")
    public List<ThreadDTO> inbox(@AuthenticationPrincipal User actor) {

        List<ChatMessage> all = messages.inbox(actor.getId());

        Map<String, ThreadDTO> threads = new LinkedHashMap<>();

        for (ChatMessage message : all) {

            User peer = message.getSender().getId().equals(actor.getId())
                ? message.getRecipient()
                : message.getSender();

            String key = message.getItem().getId() + ":" + peer.getId();

            if (threads.containsKey(key)) {
                continue;
            }

            long unread = all.stream()
                .filter(m -> m.getItem().getId().equals(message.getItem().getId()))
                .filter(m -> m.getSender().getId().equals(peer.getId()))
                .filter(m -> m.getRecipient().getId().equals(actor.getId()))
                .filter(m -> m.getReadAt() == null)
                .count();

            threads.put(key, new ThreadDTO(
                message.getItem().getId(),
                message.getItem().getTitle(),
                ProfileDTO.from(peer),
                message.getContent(),
                message.getCreatedAt(),
                unread
            ));
        }

        return new ArrayList<>(threads.values());
    }

    // Busca as mensagens de uma conversa
    @GetMapping
    public List<MessageDTO> conversation(
        @AuthenticationPrincipal User actor,
        @RequestParam Long itemId,
        @RequestParam Long peerId
    ) {

        checkParticipants(actor, itemId, peerId);

        List<ChatMessage> conversation =
            messages.conversation(itemId, actor.getId(), peerId);

        return conversation.stream()
            .map(message -> {
                if (message.getRecipient().getId().equals(actor.getId())) {
                    message.setReadAt(LocalDateTime.now());
                }

                return MessageDTO.from(message);
            })
            .toList();
    }

    // Envia uma mensagem
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public MessageDTO send(
        @AuthenticationPrincipal User actor,
        @RequestBody SendMessage request
    ) {

        if (request.itemId() == null || request.recipientId() == null) {
            throw new IllegalArgumentException("Informe o item e o destinatário.");
        }

        Item item = checkParticipants(actor, request.itemId(), request.recipientId());

        User sender = users.findById(actor.getId()).orElseThrow();

        User recipient = users.findById(request.recipientId())
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Destinatário não encontrado."
            ));

        ChatMessage message = new ChatMessage();

        message.setItem(item);
        message.setSender(sender);
        message.setRecipient(recipient);
        message.setContent(Inputs.text(request.content(), "Mensagem", 2000));
        message.setCreatedAt(LocalDateTime.now());

        return MessageDTO.from(messages.save(message));
    }

    // Verifica se os participantes podem acessar a conversa
    private Item checkParticipants(User actor, Long itemId, Long peerId) {

        Item item = items.findById(itemId)
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Item não encontrado."
            ));

        Long ownerId = item.getUserID().getId();

        // Não permite conversar consigo mesmo
        if (actor.getId().equals(peerId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }

        // A conversa precisa envolver o dono do anúncio
        if (!actor.getId().equals(ownerId) && !peerId.equals(ownerId)) {
            throw new ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "Esta conversa deve envolver o anunciante do item."
            );
        }

        // O dono só pode responder depois que o interessado iniciar
        if (actor.getId().equals(ownerId)
            && messages.conversation(itemId, actor.getId(), peerId).isEmpty()) {

            throw new ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "O interessado precisa iniciar a conversa."
            );
        }

        return item;
    }
}
