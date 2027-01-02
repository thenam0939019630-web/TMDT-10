package com.group4.ecommerceplatform.repositories;

import com.group4.ecommerceplatform.entities.ChatMessage;
import com.group4.ecommerceplatform.entities.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ChatMessageRepository extends JpaRepository<ChatMessage, Long> {

    @Query("SELECT m FROM ChatMessage m WHERE (m.type=0 AND m.sender.id = :userId) OR (m.type=1 AND m.receiver.id = :userId) ORDER BY m.createdAt ASC, m.id ASC")
    List<ChatMessage> findChatHistoryByUserId(@Param("userId") Integer userId);

    @Query("SELECT DISTINCT u FROM User u WHERE " +
           "u.id IN (SELECT m.sender.id FROM ChatMessage m WHERE m.type = 0) OR " +
           "u.id IN (SELECT m.receiver.id FROM ChatMessage m WHERE m.type = 1)")
    List<User> findAllCustomersWithMessages();

    @Query("SELECT m FROM ChatMessage m WHERE m.sender.id = :customerId OR m.receiver.id = :customerId ORDER BY m.createdAt DESC")
    List<ChatMessage> findLastMessageByCustomerId(@Param("customerId") Integer customerId);
}
