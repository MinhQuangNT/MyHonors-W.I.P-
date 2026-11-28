package com.example.honorsserver;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

public interface PostVoteRepository extends JpaRepository<PostVoteEntity, UUID> {
    Optional<PostVoteEntity> findByPost_IdAndVoterId(UUID postId, String voterId);

    List<PostVoteEntity> findAllByPost_Id(UUID postId);
}