package com.example.yikyakclone_java;

// a container for data to send to a web server.
// When passed to a Retrofit service method, the Gson converter transforms
// this object into a JSON format.
public class CreatePostRequest {
    private final String content;

    public CreatePostRequest(String content) {
        this.content = content;
    }

    public String getContent() {
        return content;
    }
}