package com.example.yikyakclone_java;

public class VoteRequest {
    private final String voterId;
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