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

@Entity
@Table(name = "post_votes", uniqueConstraints = @UniqueConstraint(name = "unique_post_voter", columnNames = {"post_id", "voter_id"}))
public class PostVoteEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(nullable = false, updatable = false)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "post_id", nullable = false)
    private PostEntity post;

    @Column(name = "voter_id", nullable = false, length = 36)
    private String voterId;

    @Column(name = "vote_value", nullable = false)
    private int value;

    protected PostVoteEntity() {
    }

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

    public void setValue(int value) {
        this.value = value;
    }
}