package com.academic.lostandfound.domain.repository;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import com.academic.lostandfound.domain.model.ChatMessage;
public interface MessageRepository extends JpaRepository<ChatMessage,Long> {
 @Query("select m from ChatMessage m where m.sender.id = :userId or m.recipient.id = :userId order by m.id desc")
 List<ChatMessage> inbox(Long userId);
 @Query("select m from ChatMessage m where m.item.id = :itemId and ((m.sender.id = :a and m.recipient.id = :b) or (m.sender.id = :b and m.recipient.id = :a)) order by m.id")
 List<ChatMessage> conversation(Long itemId,Long a,Long b);
}
