package com.example.honorsserver;

// send the Android app the post details, total score, and current viewer's vote.
public record PostResponse(
        String id,
        String authorName,
        String content,
        String timestamp,
        boolean isFromProfessor,
        int score,
        int viewerVote
) {}