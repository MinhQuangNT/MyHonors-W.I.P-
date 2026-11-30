package com.example.yikyakclone_java;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.Gravity;
import android.view.MenuItem;
import android.view.ViewGroup;
import android.view.View;
import android.widget.ImageButton;
import android.widget.PopupWindow;
import android.widget.Toast;

import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.android.material.navigation.NavigationView;

import java.util.ArrayList;
import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class MainActivity extends AppCompatActivity {
    private PostAdapter adapter;
    private List<Post> posts;
    private RecyclerView recyclerView;
    private SwipeRefreshLayout swipeRefreshLayout;
    private PopupWindow sortPopup;
    private int selectedSortId = R.id.sortRecent;
    private Call<List<Post>> feedCall;
    private String voterId;

    // get the result when the new post screen closes.
    ActivityResultLauncher<Intent> activityResultLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> { // get the post text if the user tapped Send.
                if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                    Intent data = result.getData();
                    String content = data.getStringExtra("postContent");
                    if (content != null && !content.trim().isEmpty()) {
                        submitPost(content.trim());
                    }
                }
            }
    );

    // set up the board screen, then load the posts.
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
        setContentView(R.layout.activity_main);
        View header = findViewById(R.id.boardHeader);

        // keep the title, buttons, and list clear of system bars and screen cutouts
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.boardScreen), (screen, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars()
                    | WindowInsetsCompat.Type.displayCutout());
            header.setPadding(0, bars.top, 0, 0);
            screen.setPadding(bars.left, 0, bars.right, bars.bottom);
            return insets;
        });
        WindowCompat.getInsetsController(getWindow(), header).setAppearanceLightStatusBars(false);

        // use same voter id when loading posts and voting.
        voterId = VoteIdentity.get(this);
        posts = new ArrayList<>();
        recyclerView = findViewById(R.id.recyclerViewPosts);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));

        // show posts and call voteOnPost when a vote is tapped.
        adapter = new PostAdapter(posts, this::voteOnPost);
        recyclerView.setAdapter(adapter);

        swipeRefreshLayout = findViewById(R.id.swipeRefreshFeed);
        swipeRefreshLayout.setColorSchemeResources(R.color.ku_maroon);
        swipeRefreshLayout.setOnRefreshListener(this::refreshPosts);

        // restore the previous sort choice before loading posts.
        if (savedInstanceState != null) {
            selectedSortId = savedInstanceState.getInt("sortId", R.id.sortRecent);
        }
        setUpSortMenu();

        loadPosts();

        // open the new post screen when the user taps +.
        FloatingActionButton fab = findViewById(R.id.fabNewPost);
        fab.setOnClickListener(v -> {
            Intent intent = new Intent(this, NewPostActivity.class);
            activityResultLauncher.launch(intent);
        });
    }

    // load the feed on startup, after changing the sort choice, or after saving a post.
    // these reloads don't show the refresh indicator.
    private void loadPosts() {
        requestPosts(false);
    }

    // pulling down reloads the feed and shows a cool spinner.
    private void refreshPosts() {
        requestPosts(true);
    }

    // ask the server for posts which are displayed according the sort.
    // voter ID lets server know which vote the user has selected.
    private void requestPosts(boolean showRefreshIndicator) {
        swipeRefreshLayout.setRefreshing(showRefreshIndicator);

        // cancel previous request if user refreshhes or changes the sort.
        if (feedCall != null) {
            feedCall.cancel();
        }
        String sort = getSortValue(selectedSortId);
        Log.d("MainActivity", "Requesting posts with sort=" + sort);
        feedCall = ApiClient.getPostsApi().getPosts(sort, voterId);

        // start the request in the background so screen stays responsive.
        feedCall.enqueue(new Callback<List<Post>>() {
            @Override
            public void onResponse(Call<List<Post>> call, Response<List<Post>> response) {
                // ignore old replies so they can't replace the current feed or stop the spinner.
                if (call != feedCall) return;
                feedCall = null;
                swipeRefreshLayout.setRefreshing(false);

                // logs -1 when there is no response body. zero means list is empty.
                int postCount = response.body() == null ? -1 : response.body().size();
                Log.d("MainActivity", "Posts response HTTP " + response.code()
                        + ", post count=" + postCount);
                if (response.isSuccessful() && response.body() != null) {
                    // retrofit gives a list of Post objects.
                    // update the list the adapter uses, then redraws the feed.
                    posts.clear();
                    posts.addAll(response.body());
                    adapter.notifyDataSetChanged();
                } else {
                    // the server returned an error.
                    // show HTTP status.
                    Toast.makeText(
                            MainActivity.this,
                            "Server returned error " + response.code(),
                            Toast.LENGTH_LONG
                    ).show();
                }
            }

            @Override
            public void onFailure(Call<List<Post>> call, Throwable error) {
                // if current request fails, stop the spinner and show error.
                if (call != feedCall) return;
                feedCall = null;
                swipeRefreshLayout.setRefreshing(false);
                Log.e("MainActivity", "Failed to load posts", error);
                Toast.makeText(
                        MainActivity.this,
                        "Couldn't load posts. Check your connection and try again.",
                        Toast.LENGTH_LONG
                ).show();
            }
        });
    }

    // set up sort menu with its items Hot, Top, and Recent
    private void setUpSortMenu() {
        ImageButton sortButton = findViewById(R.id.btnSortPosts);
        NavigationView menu = (NavigationView) getLayoutInflater().inflate(R.layout.post_sort_popup, null);
        updateSortButton(sortButton, menu.getMenu().findItem(selectedSortId));

        sortPopup = new PopupWindow(menu,
                getResources().getDimensionPixelSize(R.dimen.sort_popup_width),
                ViewGroup.LayoutParams.WRAP_CONTENT, true);
        sortPopup.setBackgroundDrawable(new ColorDrawable(getColor(R.color.sort_surface)));
        sortPopup.setOutsideTouchable(true);
        sortPopup.setElevation(getResources().getDimension(R.dimen.sort_popup_elevation));
        sortButton.setOnClickListener(anchor -> {
            // replace the current sort's icon with a temp check mark
            MenuItem selected = menu.getMenu().findItem(selectedSortId);
            Drawable originalIcon = selected.getIcon();
            menu.setCheckedItem(selectedSortId);
            selected.setIcon(R.drawable.ic_sort_check);

            // put its regular icon back when menu closes
            sortPopup.setOnDismissListener(() -> selected.setIcon(originalIcon));
            sortPopup.showAsDropDown(anchor, 0, 0, Gravity.END);
        });
        menu.setNavigationItemSelectedListener(item -> {
            sortPopup.dismiss();

            // reload feed if sort changed
            if (item.getItemId() != selectedSortId) {
                selectedSortId = item.getItemId();
                updateSortButton(sortButton, item);
                loadPosts();
            }
            return true;
        });
    }

    // show the current sort's icon and give the button a label for screen readers.
    private void updateSortButton(ImageButton button, MenuItem item) {
        button.setImageDrawable(item.getIcon());
        button.setContentDescription(getString(R.string.sort_description, item.getTitle()));
    }

    // close the menu and cancel the feed request when the activity is destroyed.
    // clearing feedCall tells a late callback to ignore the request.
    @Override
    protected void onDestroy() {
        sortPopup.dismiss();
        if (feedCall != null) {
            feedCall.cancel();
            feedCall = null;
        }
        super.onDestroy();
    }

    // save the sort choice so onCreate can restore a screen refreshes.
    @Override
    protected void onSaveInstanceState(Bundle state) {
        super.onSaveInstanceState(state);
        state.putInt("sortId", selectedSortId);
    }

    // convert the selected menu item's ID to the sort value the server expects.
    private String getSortValue(int itemId) {
        if (itemId == R.id.sortHot) {
            return "hot";
        }
        if (itemId == R.id.sortTop) {
            return "top";
        }
        return "recent";
    }

    // put the draft text in a request objet and send it to the server as JSON.
    private void submitPost(String content) {
        ApiClient.getPostsApi().createPost(new CreatePostRequest(content))
                .enqueue(new Callback<Post>() {
                    @Override
                    public void onResponse(Call<Post> call, Response<Post> response) {
                        // after the server saves the post, reload the feed so it appears
                        // where it belongs in the current sort order.
                        if (response.isSuccessful()) {
                            Toast.makeText(MainActivity.this, "Post submitted.", Toast.LENGTH_SHORT).show();
                            loadPosts();
                        } else {
                            Toast.makeText(
                                    MainActivity.this,
                                    "Post wasn't accepted. Server returned error " + response.code(),
                                    Toast.LENGTH_LONG
                            ).show();
                        }
                    }

                    @Override
                    public void onFailure(Call<Post> call, Throwable error) {
                        Toast.makeText(
                                MainActivity.this,
                                "Couldn't submit post. Check that the server is running.",
                                Toast.LENGTH_LONG
                        ).show();
                    }
                });
    }

    // upvote is +1, downvote is -1, and tapping the same arrow again
    // sends 0, which removes the vote.
    private void voteOnPost(Post post, int requestedVote) {
        int voteValue = post.getViewerVote() == requestedVote ? 0 : requestedVote;

        // the server needs post ID to know which post to update.
        if (post.getId() == null || post.getId().isEmpty()) {
            Toast.makeText(this, "Voting is unavailable for this post because its ID is missing.",
                    Toast.LENGTH_LONG).show();
            return;
        }

        // ignore another tap on this post while the first vote is
        // waiting for a reply.
        if (!adapter.beginVote(post.getId(), voteValue)) return;

        // send which post was voted on, who voted, and their new vote value.
        ApiClient.getPostsApi().voteOnPost(
                post.getId(),
                new VoteRequest(voterId, voteValue)
        ).enqueue(new Callback<Post>() { // executes request in background (async), which
            // prevents UI freezing. Callback handles result once server responds.
            @Override
            public void onResponse(Call<Post> call, Response<Post> response) {
                if (isDestroyed()) return;
                Post saved = response.body();

                // confirm the vote if the reply contains the same post
                if (response.isSuccessful() && saved != null && post.getId().equals(saved.getId())) {
                    adapter.finishVote(post.getId(), saved);

                    // a new vote can change the post's position in Hot or Top
                    if (selectedSortId != R.id.sortRecent || feedCall != null) {
                        loadPosts();
                    }
                } else {
                    // if server fails to confirm the vote, undo it and show the last known score and selection.
                    adapter.finishVote(post.getId(), null);
                    String message = response.isSuccessful()
                            ? "The server could not confirm this vote. Pull down to refresh."
                            : "Couldn't save your vote (HTTP " + response.code() + ").";
                    Toast.makeText(MainActivity.this, message, Toast.LENGTH_LONG).show();
                }
            }

            @Override
            public void onFailure(Call<Post> call, Throwable error) {
                if (isDestroyed()) return;
                adapter.finishVote(post.getId(), null);
                Toast.makeText(
                        MainActivity.this,
                        "Couldn't save your vote. Check your connection.",
                        Toast.LENGTH_LONG
                ).show();
            }
        });
    }
}
