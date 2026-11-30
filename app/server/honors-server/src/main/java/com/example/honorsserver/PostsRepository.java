package com.example.honorsserver;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

// spring Data provides the basic post operations, such as saving and finding by ID.
public interface PostsRepository extends JpaRepository<PostEntity, UUID> {
    // fetch posts from the database with the newest first.
    List<PostEntity> findAllByOrderByCreatedAtDesc();
    // calling the method executes SELECT * FROM posts ORDER BY created_at DESC;
}