package com.example.yikyakclone_java;

import java.util.List;
import retrofit2.Call;
import retrofit2.http.GET;
import retrofit2.http.Body;
import retrofit2.http.POST;
import retrofit2.http.PUT;
import retrofit2.http.Path;
import retrofit2.http.Query;

// each method in PostApi interface represents a specific API endpoint.
public interface PostsApi {
    // send sort and voter ID as query parameters and read back the list of posts.
    @GET("api/posts") // GET request to api/posts
    Call<List<Post>> getPosts(
            @Query("sort") String sort,
            @Query("voterId") String voterId
    ); // appened key-value pairs to the URL like api/posts?sort=hot&voterId=123

    // send the draft as JSON and read back the newly created post.
    @POST("api/posts") // POST request to api/posts
    Call<Post> createPost(@Body CreatePostRequest request); //CreatePostRequest is
    // converted into JSON and sent to the server.

    // put the post ID in the URL and the voter ID and vote value in the JSON body.
    @PUT("api/posts/{postId}/vote")
    Call<Post> voteOnPost(
            @Path("postId") String postId, // replaces the {postId} in the URL with the string
            @Body VoteRequest request // sends a VoteRequest object as the JSON body.
    ); // returns an updated Post object.
}