package com.example.yikyakclone_java;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.TextView;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

// turn each Post into a card that RecyclerView can create and reuse.
public class PostAdapter extends RecyclerView.Adapter<PostAdapter.PostViewHolder> {

    // pass arrow taps back to MainActivity, which sends the vote to the server.
    public interface OnVoteSelectedListener {
        void onVoteSelected(Post post, int value);
    }

    // keep the preview vote for each post while its request is waiting for a reply.
    private final Map<String, Integer> pendingVotes = new HashMap<>();
    private final List<Post> posts;
    private final OnVoteSelectedListener voteSelectedListener;

    // keep the same posts list that MainActivity updates when it reloads the feed.
    public PostAdapter(List<Post> posts, OnVoteSelectedListener voteSelectedListener) {
        this.posts = posts;
        this.voteSelectedListener = voteSelectedListener;
    }

    // create the card's views. RecyclerView attaches the card to the list.
    @NonNull
    @Override
    public PostViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_post, parent, false);
        return new PostViewHolder(view);
    }

    // fill a new or reused card with the post at this list position.
    @Override
    public void onBindViewHolder(@NonNull PostViewHolder holder, int position) {
        Post post = posts.get(position);

        holder.tvAuthorName.setText(post.getAuthorName());
        holder.tvContent.setText(post.getContent());
        holder.tvTimestamp.setText(post.getTimestamp());
        // show a pending vote if there is one. A pending 0 means the viewer removed the vote.
        // otherwise, show the vote from the server.
        Integer pending = pendingVotes.get(post.getId());
        int displayedVote = pending == null ? post.getViewerVote() : pending;
        // replace the viewer's old vote in the score with the one shown on screen.
        // like, switching from +1 to -1 changes the score by -2.
        int displayedScore = post.getScore() + displayedVote - post.getViewerVote();
        holder.tvVoteScore.setText(String.valueOf(displayedScore));
        // set both arrows on each bind because RecyclerView can reuse this card.
        holder.tvUpvote.setSelected(displayedVote == 1);
        holder.tvDownvote.setSelected(displayedVote == -1);
        // disable both arrows on this post until the pending vote finishes.
        holder.tvUpvote.setEnabled(pending == null);
        holder.tvDownvote.setEnabled(pending == null);

        // show the professor badge on posts flagged by the server.
        holder.tvProfessorBadge.setVisibility(post.isFromProfessor() ? View.VISIBLE : View.GONE);

        // send +1 for the up arrow and -1 for the down arrow to the listener.
        holder.tvUpvote.setOnClickListener(view ->
                voteSelectedListener.onVoteSelected(post, 1));
        holder.tvDownvote.setOnClickListener(view ->
                voteSelectedListener.onVoteSelected(post, -1));
    }

    // preview the vote immediately. Return false if this post already has a vote in progress.
    boolean beginVote(String postId, int value) {
        if (pendingVotes.containsKey(postId)) return false;
        pendingVotes.put(postId, value);
        updateVoteRow(postId, null);
        return true;
    }

    // clear the preview and redraw the card with the saved post when available.
    void finishVote(String postId, Post savedPost) {
        pendingVotes.remove(postId);
        updateVoteRow(postId, savedPost);
    }

    // find the card by post ID because its position may change after a feed reload.
    private void updateVoteRow(String postId, Post savedPost) {
        for (int i = 0; i < posts.size(); i++) {
            if (postId.equals(posts.get(i).getId())) {
                // use a confirmed reply if supplied. Otherwise keep the last post data in the list.
                if (savedPost != null) posts.set(i, savedPost);
                notifyItemChanged(i);
                return;
            }
        }
    }

    // tell RecyclerView how many post cards to show.
    @Override
    public int getItemCount() {
        return posts.size();
    }

    // keep the views for one card so the adapter can fill them again when the card is reused.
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
            tvUpvote = itemView.findViewById(R.id.tvUpvote);
            tvDownvote = itemView.findViewById(R.id.tvDownvote);
            tvVoteScore = itemView.findViewById(R.id.tvVoteScore);
        }
    }

}
