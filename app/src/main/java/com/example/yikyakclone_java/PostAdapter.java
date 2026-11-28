package com.example.yikyakclone_java;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.TextView;

import java.util.List;
import java.util.HashMap;
import java.util.Map;

public class PostAdapter extends RecyclerView.Adapter<PostAdapter.PostViewHolder> {
    public interface OnVoteSelectedListener {
        void onVoteSelected(Post post, int value);
    }
    private final List<Post> posts;
    private final Map<String, Integer> pendingVotes = new HashMap<>();
    private final OnVoteSelectedListener voteSelectedListener;

    public PostAdapter(List<Post> posts, OnVoteSelectedListener voteSelectedListener)
    {
        this.posts = posts;
        this.voteSelectedListener = voteSelectedListener;
    }

    @NonNull
    @Override
    public PostViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()) //inflate a layout from context
                .inflate(R.layout.item_post, parent, false); //passing true is redundant
        return new PostViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull PostViewHolder holder, int position) {
        Post post = posts.get(position);

        holder.tvAuthorName.setText(post.getAuthorName());
        holder.tvContent.setText(post.getContent());
        holder.tvTimestamp.setText(post.getTimestamp());
        Integer pending = pendingVotes.get(post.getId());
        int displayedVote = pending == null ? post.getViewerVote() : pending;
        int displayedScore = post.getScore() + displayedVote - post.getViewerVote();
        holder.tvVoteScore.setText(String.valueOf(displayedScore));
        holder.tvUpvote.setSelected(displayedVote == 1);
        holder.tvDownvote.setSelected(displayedVote == -1);
        holder.tvUpvote.setEnabled(pending == null);
        holder.tvDownvote.setEnabled(pending == null);

        // Show the badge only for professors
        holder.tvProfessorBadge.setVisibility(post.isFromProfessor() ? View.VISIBLE : View.GONE);

        holder.tvUpvote.setOnClickListener(view ->
                voteSelectedListener.onVoteSelected(post, 1));
        holder.tvDownvote.setOnClickListener(view ->
                voteSelectedListener.onVoteSelected(post, -1));
    }

    boolean beginVote(String postId, int value) {
        if (pendingVotes.containsKey(postId)) return false;
        pendingVotes.put(postId, value);
        updateVoteRow(postId, null);
        return true;
    }

    private void updateVoteRow(String postId, Post savedPost) {
        for (int i = 0; i < posts.size(); i++) {
            if (postId.equals(posts.get(i).getId())) {
                if (savedPost != null) posts.set(i, savedPost);
                notifyItemChanged(i);
                return;
            }
        }
    }

    void finishVote(String postId, Post savedPost) {
        pendingVotes.remove(postId);
        updateVoteRow(postId, savedPost);
    }

    @Override
    public int getItemCount() {
        return posts.size();
    }

    static class PostViewHolder extends RecyclerView.ViewHolder {
        TextView tvAuthorName, tvContent, tvTimestamp, tvProfessorBadge;
        TextView tvVoteScore;
        ImageButton tvUpvote, tvDownvote;


        PostViewHolder(@NonNull View itemView) {
            super(itemView);
            tvAuthorName = itemView.findViewById(R.id.tvAuthorName);
            tvContent = itemView.findViewById(R.id.tvContent);
            tvTimestamp = itemView.findViewById(R.id.tvTimestamp);
            tvProfessorBadge = itemView.findViewById(R.id.tvProfessorBadge);
            tvVoteScore = itemView.findViewById(R.id.tvVoteScore);
            tvUpvote = itemView.findViewById(R.id.tvUpvote);
            tvDownvote = itemView.findViewById(R.id.tvDownvote);
        }
    }

}