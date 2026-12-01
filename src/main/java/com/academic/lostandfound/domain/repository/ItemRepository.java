package com.academic.lostandfound.domain.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import com.academic.lostandfound.domain.model.Item;
import com.academic.lostandfound.domain.user.User;

@Repository
public interface ItemRepository extends JpaRepository<Item, Long> {

    List<Item> findAllByDeletedFalse();

    boolean existsByUserIdAndTitle(User user, String title);
    
}
