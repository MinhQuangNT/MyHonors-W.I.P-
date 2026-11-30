package com.example.honorsserver;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.Duration;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;


// handle the feed, post creation, and voting requests sent by the Android app.
@RestController
@RequestMapping("/api/posts")
public class PostController {
    private static final int MAX_POST_LENGTH = 256;
    private static final DateTimeFormatter TIMESTAMP_FORMAT = DateTimeFormatter.ofPattern("MMM d, h:mm a", Locale.getDefault());

    private final PostsRepository postsRepository;
    private final PostVoteRepository postVoteRepository;
    // spring supplies the repositories used to read and save posts and votes.
    public PostController(PostsRepository postsRepository, PostVoteRepository postVoteRepository) {
        this.postsRepository = postsRepository;
        this.postVoteRepository = postVoteRepository;
    }

    // load the feed with each post's total score and the requesting viewer's vote.
    @GetMapping
    @Transactional(readOnly = true)
    public List<PostResponse> getPosts(
            @RequestParam(defaultValue = "recent") String sort,
            @RequestParam(required = false) String voterId
    ) {
        String normalizedVoterId = normalizeVoterId(voterId);
        List<PostEntity> posts = postsRepository.findAll();
        Map<UUID, Integer> scores = new HashMap<>();
        Map<UUID, Integer> currentVotes = new HashMap<>();

        // Add each vote to its post's score. Save this viewer's vote separately
        // so the app knows which arrow to highlight.
        for (PostVoteEntity vote : postVoteRepository.findAll()) {
            UUID postId = vote.getPost().getId();
            scores.merge(postId, vote.getValue(), Integer::sum);
            if (normalizedVoterId != null && normalizedVoterId.equals(vote.getVoterId())) {
                currentVotes.put(postId, vote.getValue());
            }
        }

        // sort Recent by newest first. Use the same order to break ties in Top and Hot.
        Comparator<PostEntity> recentFirst =
                Comparator.comparing(PostEntity::getCreatedAt).reversed();
        String selectedSort = sort.toLowerCase(Locale.ROOT);
        if ("recent".equals(selectedSort)) {
            posts.sort(recentFirst);
        // top ranks posts by the sum of their upvotes and downvotes.
        } else if ("top".equals(selectedSort)) {
            posts.sort(Comparator.comparingInt(
                    (PostEntity post) -> scores.getOrDefault(post.getId(), 0)
            ).reversed().thenComparing(recentFirst));
        // hot adjusts the score using the age of the post. Use one clock time for the whole sort.
        } else if ("hot".equals(selectedSort)) {
            LocalDateTime now = LocalDateTime.now();
            posts.sort(Comparator.comparingDouble(
                    (PostEntity post) -> hotRank(post, scores.getOrDefault(post.getId(), 0), now)
            ).reversed().thenComparing(recentFirst));
        } else {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Sort must be hot, top, or recent.");
        }

        // keep the sorted order when building the response. Use 0 for missing scores or votes.
        return posts.stream()
                .map(post -> toResponse(
                        post,
                        scores.getOrDefault(post.getId(), 0),
                        currentVotes.getOrDefault(post.getId(), 0)
                ))
                .toList();
    }

    // validate the draft, create a post in the database, and return the saved post.
    @PostMapping
    public ResponseEntity<PostResponse> createPost(@RequestBody CreatePostRequest request) {
        if (request == null || request.content() == null || request.content().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Post content can't be empty.");
        }

        // check the length after trimming spaces from both ends of the draft.
        String content = request.content().trim();
        if (content.length() > MAX_POST_LENGTH) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Post content can't exceed " + MAX_POST_LENGTH + " characters."
            );
        }

        // new posts start as anonymous and have the professor flag set to false.
        PostEntity savedPost = postsRepository.save(new PostEntity(
                "Anonymous",
                content,
                LocalDateTime.now(),
                false
        ));

        // return HTTP 201 (Created). A brand-new post starts with a score and viewer vote of 0.
        return ResponseEntity.status(HttpStatus.CREATED).body(toResponse(savedPost, 0, 0));
    }

    // save or remove this viewer's vote, then return the updated score.
    @PutMapping("/{postId}/vote")
    @Transactional
    public PostResponse voteOnPost(
            @PathVariable UUID postId,
            @RequestBody VoteRequest request
    ) {
        // use +1 for upvote, -1 for downvote, and 0 to remove a vote.
        if (request == null || (request.value() != -1 && request.value() != 0 && request.value() != 1)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Vote must be -1, 0, or 1.");
        }
        String voterId = normalizeVoterId(request.voterId());
        if (voterId == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "A voter ID is required.");
        }

        // find the post and look up any vote this viewer already has on it.
        PostEntity post = postsRepository.findById(postId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Post not found."));
        var existingVote = postVoteRepository.findByPost_IdAndVoterId(postId, voterId);

        // delete the vote for 0. For an arrow vote, update the existing row or create one.
        if (request.value() == 0) {
            existingVote.ifPresent(postVoteRepository::delete);
        } else if (existingVote.isPresent()) {
            // JPA tracks changes to the loaded row and writes them automatically.
            existingVote.get().setValue(request.value());
        } else {
            postVoteRepository.save(new PostVoteEntity(post, voterId, request.value()));
        }

        // add up the saved votes and find this viewer's new vote for the response.
        List<PostVoteEntity> votes = postVoteRepository.findAllByPost_Id(postId);
        int score = votes.stream().mapToInt(PostVoteEntity::getValue).sum();
        int currentVote = votes.stream()
                .filter(vote -> voterId.equals(vote.getVoterId()))
                .mapToInt(PostVoteEntity::getValue)
                .findFirst()
                .orElse(0);
        return toResponse(post, score, currentVote);
    }

    // treat a missing ID as absent. Convert a valid UUID to the same format every time.
    private String normalizeVoterId(String voterId) {
        if (voterId == null || voterId.isBlank()) {
            return null;
        }
        try {
            return UUID.fromString(voterId.trim()).toString();
        } catch (IllegalArgumentException error) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Voter ID must be a UUID.");
        }
    }

    // divide the score by a value that grows with the post's age.
    // for equal positive scores, the newer post ranks higher.
    private double hotRank(PostEntity post, int score, LocalDateTime now) {
        double ageHours = Math.max(0,
                Duration.between(post.getCreatedAt(), now).toMinutes() / 60.0);
        return score / Math.pow(ageHours + 2.0, 1.5);
    }

    // turn the database post into the JSON response model with a display-ready timestamp.
    private PostResponse toResponse(PostEntity post, int score, int currentVote) {
        return new PostResponse(
                post.getId().toString(),
                post.getAuthorName(),
                post.getContent(),
                post.getCreatedAt().format(TIMESTAMP_FORMAT),
                post.isFromProfessor(),
                score,
                currentVote
        );
    }
}