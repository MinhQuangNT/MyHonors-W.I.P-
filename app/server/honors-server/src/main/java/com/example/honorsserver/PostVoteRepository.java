package com.example.honorsserver;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

//sSpring Data provides database operations for vote rows and builds queries from method names.
public interface PostVoteRepository extends JpaRepository<PostVoteEntity, UUID> {
    // find this voter's row for a specific post, if one exists.
    Optional<PostVoteEntity> findByPost_IdAndVoterId(UUID postId, String voterId);

    // get every vote on one post so the controller can calculate its total score.
    List<PostVoteEntity> findAllByPost_Id(UUID postId);
}