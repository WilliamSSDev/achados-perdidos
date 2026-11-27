package com.academic.lostandfound.domain.model;
import java.time.LocalDateTime;
import jakarta.persistence.*;
import lombok.*;
import com.academic.lostandfound.domain.user.User;
@Entity @Getter @Setter @NoArgsConstructor
public class ChatMessage {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @ManyToOne(optional=false) @JoinColumn(name="item_id") private Item item;
 @ManyToOne(optional=false) @JoinColumn(name="sender_id") private User sender;
 @ManyToOne(optional=false) @JoinColumn(name="recipient_id") private User recipient;
 @Column(nullable=false,length=2000) private String content;
 @Column(nullable=false) private LocalDateTime createdAt;
 private LocalDateTime readAt;
}
