package com.example.honorsserver;

// record class that auto generates constructor, getters, equals, hashcode, toString.
// used to map an incoming JSON request from the API.
// Since Gson is used, the library uses this record to deserializes the JSON data.
public record CreatePostRequest(String content) {

}