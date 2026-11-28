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


@RestController
@RequestMapping("/api/posts")
public class PostController {
    private static final int MAX_POST_LENGTH = 256;
    private static final DateTimeFormatter TIMESTAMP_FORMAT = DateTimeFormatter.ofPattern("MMM d, h:mm a", Locale.getDefault());

    private final PostsRepository postsRepository;
    private final PostVoteRepository postVoteRepository;
    public PostController(PostsRepository postsRepository, PostVoteRepository postVoteRepository) {
        this.postsRepository = postsRepository;
        this.postVoteRepository = postVoteRepository;
    }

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

        for (PostVoteEntity vote : postVoteRepository.findAll()) {
            UUID postId = vote.getPost().getId();
            scores.merge(postId, vote.getValue(), Integer::sum);
            if (normalizedVoterId != null && normalizedVoterId.equals(vote.getVoterId())) {
                currentVotes.put(postId, vote.getValue());
            }
        }

        Comparator<PostEntity> recentFirst =
                Comparator.comparing(PostEntity::getCreatedAt).reversed();
        String selectedSort = sort.toLowerCase(Locale.ROOT);
        if ("recent".equals(selectedSort)) {
            posts.sort(recentFirst);
        } else if ("top".equals(selectedSort)) {
            posts.sort(Comparator.comparingInt(
                    (PostEntity post) -> scores.getOrDefault(post.getId(), 0)
            ).reversed().thenComparing(recentFirst));
        } else if ("hot".equals(selectedSort)) {
            LocalDateTime now = LocalDateTime.now();
            posts.sort(Comparator.comparingDouble(
                    (PostEntity post) -> hotRank(post, scores.getOrDefault(post.getId(), 0), now)
            ).reversed().thenComparing(recentFirst));
        } else {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Sort must be hot, top, or recent.");
        }

        return posts.stream()
                .map(post -> toResponse(
                        post,
                        scores.getOrDefault(post.getId(), 0),
                        currentVotes.getOrDefault(post.getId(), 0)
                ))
                .toList();
    }

    @PostMapping
    public ResponseEntity<PostResponse> createPost(@RequestBody CreatePostRequest request) {
        if (request == null || request.content() == null || request.content().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Post content can't be empty.");
        }

        String content = request.content().trim();
        if (content.length() > MAX_POST_LENGTH) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Post content can't exceed " + MAX_POST_LENGTH + " characters."
            );
        }

        PostEntity savedPost = postsRepository.save(new PostEntity(
                "Anonymous",
                content,
                LocalDateTime.now(),
                false
        ));

        return ResponseEntity.status(HttpStatus.CREATED).body(toResponse(savedPost, 0, 0));
    }

    @PutMapping("/{postId}/vote")
    @Transactional
    public PostResponse voteOnPost(
            @PathVariable UUID postId,
            @RequestBody VoteRequest request
    ) {
        if (request == null || (request.value() != -1 && request.value() != 0 && request.value() != 1)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Vote must be -1, 0, or 1.");
        }
        String voterId = normalizeVoterId(request.voterId());
        if (voterId == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "A voter ID is required.");
        }

        PostEntity post = postsRepository.findById(postId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Post not found."));
        var existingVote = postVoteRepository.findByPost_IdAndVoterId(postId, voterId);

        if (request.value() == 0) {
            existingVote.ifPresent(postVoteRepository::delete);
        } else if (existingVote.isPresent()) {
            existingVote.get().setValue(request.value());
        } else {
            postVoteRepository.save(new PostVoteEntity(post, voterId, request.value()));
        }

        List<PostVoteEntity> votes = postVoteRepository.findAllByPost_Id(postId);
        int score = votes.stream().mapToInt(PostVoteEntity::getValue).sum();
        int currentVote = votes.stream()
                .filter(vote -> voterId.equals(vote.getVoterId()))
                .mapToInt(PostVoteEntity::getValue)
                .findFirst()
                .orElse(0);
        return toResponse(post, score, currentVote);
    }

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

    private double hotRank(PostEntity post, int score, LocalDateTime now) {
        double ageHours = Math.max(0,
                Duration.between(post.getCreatedAt(), now).toMinutes() / 60.0);
        return score / Math.pow(ageHours + 2.0, 1.5);
    }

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