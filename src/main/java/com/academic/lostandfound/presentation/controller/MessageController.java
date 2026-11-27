package com.academic.lostandfound.presentation.controller;
import java.time.LocalDateTime;
import java.util.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import com.academic.lostandfound.domain.repository.*;
import com.academic.lostandfound.domain.model.*;
import com.academic.lostandfound.domain.user.User;
import lombok.RequiredArgsConstructor;
@RestController @RequestMapping("/messages") @RequiredArgsConstructor @Transactional
public class MessageController {
 private final MessageRepository messages;
 private final ItemRepository items;
 private final UserRepository users;
 public record SendMessage(Long itemId,Long recipientId,String content) {}
 public record MessageDTO(Long id,Long senderId,Long recipientId,String content,LocalDateTime createdAt,boolean read) {
  static MessageDTO from(ChatMessage m) { return new MessageDTO(m.getId(),m.getSender().getId(),m.getRecipient().getId(),m.getContent(),m.getCreatedAt(),m.getReadAt()!=null); }
 }
 public record ThreadDTO(Long itemId,String itemTitle,ProfileDTO peer,String lastMessage,LocalDateTime createdAt,long unread) {}
 @GetMapping("/inbox") public List<ThreadDTO> inbox(@AuthenticationPrincipal User actor) {
  List<ChatMessage> all=messages.inbox(actor.getId()); Map<String,ThreadDTO> threads=new LinkedHashMap<>();
  for(ChatMessage m:all) {
   User peer=m.getSender().getId().equals(actor.getId()) ? m.getRecipient() : m.getSender();
   String key=m.getItem().getId()+":"+peer.getId();
   if(!threads.containsKey(key)) {
    long unread=all.stream().filter(x->x.getItem().getId().equals(m.getItem().getId()) && x.getSender().getId().equals(peer.getId()) && x.getRecipient().getId().equals(actor.getId()) && x.getReadAt()==null).count();
    threads.put(key,new ThreadDTO(m.getItem().getId(),m.getItem().getTitle(),ProfileDTO.from(peer),m.getContent(),m.getCreatedAt(),unread));
   }
  }
  return new ArrayList<>(threads.values());
 }
 @GetMapping public List<MessageDTO> conversation(@AuthenticationPrincipal User actor,@RequestParam Long itemId,@RequestParam Long peerId) {
  checkParticipants(actor,itemId,peerId);
  return messages.conversation(itemId,actor.getId(),peerId).stream().map(m->{if(m.getRecipient().getId().equals(actor.getId())) m.setReadAt(LocalDateTime.now());return MessageDTO.from(m);}).toList();
 }
 @PostMapping @ResponseStatus(HttpStatus.CREATED) public MessageDTO send(@AuthenticationPrincipal User actor,@RequestBody SendMessage request) {
  if(request.itemId()==null || request.recipientId()==null) throw new IllegalArgumentException("Informe o item e o destinatário.");
  Item item=checkParticipants(actor,request.itemId(),request.recipientId());
  ChatMessage m=new ChatMessage();m.setItem(item);m.setSender(users.findById(actor.getId()).orElseThrow());m.setRecipient(users.findById(request.recipientId()).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Destinatário não encontrado.")));
  m.setContent(Inputs.text(request.content(),"Mensagem",2000));m.setCreatedAt(LocalDateTime.now());return MessageDTO.from(messages.save(m));
 }
 private Item checkParticipants(User actor,Long itemId,Long peerId) {
  Item item=items.findById(itemId).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Item não encontrado."));
  Long owner=item.getUserID().getId();
  if(actor.getId().equals(peerId) || (!actor.getId().equals(owner) && !peerId.equals(owner))) throw new ResponseStatusException(HttpStatus.FORBIDDEN,"Esta conversa deve envolver o anunciante do item.");
  if(actor.getId().equals(owner) && messages.conversation(itemId,actor.getId(),peerId).isEmpty()) throw new ResponseStatusException(HttpStatus.FORBIDDEN,"O interessado precisa iniciar a conversa.");
  return item;
 }
}
