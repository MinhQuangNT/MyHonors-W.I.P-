package com.example.yikyakclone_java;

// hold the two fields Retrofit sends in the vote request body.
public class VoteRequest {
    private final String voterId;
    // send +1 to upvote, -1 to downvote, and 0 to remove the current vote.
    private final int value;

    public VoteRequest(String voterId, int value) {
        this.voterId = voterId;
        this.value = value;
    }

    public String getVoterId() {
        return voterId;
    }

    public int getValue() {
        return value;
    }
}