package com.example.honorsserver;

// read the voter ID and vote value from the JSON body of a vote request.
public record VoteRequest(String voterId, int value) {
}