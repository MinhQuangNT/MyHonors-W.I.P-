package com.example.honorsserver;

import java.util.UUID;

import jakarta.persistence.Entity;
import jakarta.persistence.Column;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

// store one vote row per post and voter ID. The database enforces that pair's uniqueness.
@Entity
@Table(name = "post_votes", uniqueConstraints = @UniqueConstraint(name = "unique_post_voter", columnNames = {"post_id", "voter_id"}))
public class PostVoteEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(nullable = false, updatable = false)
    private UUID id;

    // link the vote to its post through post_id. JPA can load the post details when needed.
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "post_id", nullable = false)
    private PostEntity post;

    // store the voter ID the Android app sends with the vote.
    @Column(name = "voter_id", nullable = false, length = 36)
    private String voterId;

    // store +1 or -1. A request with 0 removes the row in PostController.
    @Column(name = "vote_value", nullable = false)
    private int value;

    // JPA uses this empty constructor when it loads a vote from the database.
    protected PostVoteEntity() {
    }

    // build a new vote for a post and voter ID.
    public PostVoteEntity(PostEntity post, String voterId, int value) {
        this.post = post;
        this.voterId = voterId;
        this.value = value;
    }

    public PostEntity getPost() {
        return post;
    }

    public String getVoterId() {
        return voterId;
    }

    public int getValue() {
        return value;
    }

    // change an existing vote when the viewer switches arrows.
    public void setValue(int value) {
        this.value = value;
    }
}