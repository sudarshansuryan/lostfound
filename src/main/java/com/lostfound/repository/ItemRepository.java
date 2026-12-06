package com.lostfound.repository;

import com.lostfound.model.Item;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ItemRepository extends JpaRepository<Item, Long> {

    List<Item> findByTypeAndStatus(Item.Type type, Item.Status status);

    List<Item> findByStatus(Item.Status status);

    List<Item> findByOwnerIdOrderByCreatedAtDesc(Long ownerId);

    long countByType(Item.Type type);

    long countByStatus(Item.Status status);
}
