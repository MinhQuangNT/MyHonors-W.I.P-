package com.example.yikyakclone_java;

import java.util.List;
import retrofit2.Call;
import retrofit2.http.GET;
import retrofit2.http.Body;
import retrofit2.http.POST;
import retrofit2.http.PUT;
import retrofit2.http.Path;
import retrofit2.http.Query;

public interface PostsApi {
    @GET("api/posts")
    Call<List<Post>> getPosts(
            @Query("sort") String sort,
            @Query("voterId") String voterId
    );

    @POST("api/posts")
    Call<Post> createPost(@Body CreatePostRequest request);

    @PUT("api/posts/{postId}/vote")
    Call<Post> voteOnPost(
            @Path("postId") String postId,
            @Body VoteRequest request
    );
}