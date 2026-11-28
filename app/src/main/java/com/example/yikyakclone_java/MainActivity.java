package com.example.yikyakclone_java;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.PopupMenu;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import android.content.Intent;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.util.Log;
import android.view.Gravity;
import android.view.MenuItem;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.PopupWindow;
import android.widget.Toast;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;
import android.graphics.Color;
import android.view.Menu;
import android.view.View;
import android.widget.TextView;


import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.android.material.navigation.NavigationView;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class MainActivity extends AppCompatActivity {
    private PostAdapter adapter;
    private List<Post> posts;
    private RecyclerView recyclerView;
    private SwipeRefreshLayout swipeRefreshLayout;
    private TextView sortButton;
    private String selectedSort = "recent";
    private String voterId;
    private int selectedSortId = R.id.sortRecent;
    private PopupWindow sortPopup;
    private Call<List<Post>> feedCall;


    ActivityResultLauncher<Intent> activityResultLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                    Intent data = result.getData();
                    String content = data.getStringExtra("postContent");
                    if (content != null && !content.trim().isEmpty()) {
                        submitPost(content.trim());
                    }
                }
            }
    );

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
        setContentView(R.layout.activity_main);
        View header = findViewById(R.id.boardHeader);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.boardScreen), (screen, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars()
                    | WindowInsetsCompat.Type.displayCutout());
            header.setPadding(0, bars.top, 0, 0);
            screen.setPadding(bars.left, 0, bars.right, bars.bottom);
            return insets;
        });
        WindowCompat.getInsetsController(getWindow(), header).setAppearanceLightStatusBars(false);

        voterId = VoteIdentity.get(this);
        posts = new ArrayList<>();
        recyclerView = findViewById(R.id.recyclerViewPosts);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        adapter = new PostAdapter(posts, this::voteOnPost);
        recyclerView.setAdapter(adapter);

        swipeRefreshLayout = findViewById(R.id.swipeRefreshFeed);
        swipeRefreshLayout.setColorSchemeResources(R.color.board_blue);
        swipeRefreshLayout.setOnRefreshListener(this::refreshPosts);

        if (savedInstanceState != null) {
            selectedSortId = savedInstanceState.getInt("sortId", R.id.sortRecent);
        }
        setUpSortMenu();

        loadPosts();

        FloatingActionButton fab = findViewById(R.id.fabNewPost);
        fab.setOnClickListener(v -> {
            Intent intent = new Intent(this, NewPostActivity.class);
            activityResultLauncher.launch(intent);
        });
    }

    private void loadPosts() {
        requestPosts(false);
    }

    private void refreshPosts() {
        requestPosts(true);
    }

    private void requestPosts(boolean showRefreshIndicator) {
        swipeRefreshLayout.setRefreshing(showRefreshIndicator);
        if (feedCall != null) {
            feedCall.cancel();
        }
        feedCall = ApiClient.getPostsApi().getPosts(getSortValue(selectedSortId), voterId);
        feedCall.enqueue(new Callback<List<Post>>() {
            @Override
            public void onResponse(Call<List<Post>> call, Response<List<Post>> response) {
                if (call != feedCall) return;
                feedCall = null;
                swipeRefreshLayout.setRefreshing(false);
                if (response.isSuccessful() && response.body() != null) {
                    posts.clear();
                    posts.addAll(response.body());
                    adapter.notifyDataSetChanged();
                } else {
                    Toast.makeText(
                            MainActivity.this,
                            "Server returned error " + response.code(),
                            Toast.LENGTH_LONG
                    ).show();
                }
            }

            @Override
            public void onFailure(Call<List<Post>> call, Throwable error) {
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
            MenuItem selected = menu.getMenu().findItem(selectedSortId);
            Drawable originalIcon = selected.getIcon();
            menu.setCheckedItem(selectedSortId);
            selected.setIcon(R.drawable.ic_sort_check);
            sortPopup.setOnDismissListener(() -> selected.setIcon(originalIcon));
            sortPopup.showAsDropDown(anchor, 0, 0, Gravity.END);
        });
        menu.setNavigationItemSelectedListener(item -> {
            sortPopup.dismiss();
            if (item.getItemId() != selectedSortId) {
                selectedSortId = item.getItemId();
                updateSortButton(sortButton, item);
                loadPosts();
            }
            return true;
        });
    }

    private void updateSortButton(ImageButton button, MenuItem item) {
        button.setImageDrawable(item.getIcon());
        button.setContentDescription(getString(R.string.sort_description, item.getTitle()));
    }

    @Override
    protected void onDestroy() {
        sortPopup.dismiss();
        if (feedCall != null) {
            feedCall.cancel();
            feedCall = null;
        }
        super.onDestroy();
    }

    @Override
    protected void onSaveInstanceState(Bundle state) {
        super.onSaveInstanceState(state);
        state.putInt("sortId", selectedSortId);
    }

    private String getSortValue(int itemId) {
        if (itemId == R.id.sortHot) {
            return "hot";
        }
        if (itemId == R.id.sortTop) {
            return "top";
        }
        if (itemId == R.id.sortRecent) {
            return "recent";
        }
        return null;
    }

    private void submitPost(String content) {
        ApiClient.getPostsApi()
                .createPost(new CreatePostRequest(content))
                .enqueue(new Callback<Post>() {
                    @Override
                    public void onResponse(Call<Post> call, Response<Post> response) {
                        if (response.isSuccessful() && response.body() != null) {
                            //posts.add(0, response.body());
                            //adapter.notifyItemInserted(0);
                            //recyclerView.scrollToPosition(0);
                            loadPosts();
                        } else {
                            Toast.makeText(
                                    MainActivity.this,
                                    "Failed to send post. Server returned error " + response.code(),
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

    private void voteOnPost(Post post, int requestedVote) {
        int voteValue = post.getViewerVote() == requestedVote ? 0 : requestedVote;
        if (post.getId() == null || post.getId().isEmpty()) {
            Toast.makeText(this, "Voting is unavailable for this post because its ID is missing.",
                    Toast.LENGTH_LONG).show();
            return;
        }
        if (!adapter.beginVote(post.getId(), voteValue)) return;

        ApiClient.getPostsApi().voteOnPost(
                post.getId(),
                new VoteRequest(voterId, voteValue)
        ).enqueue(new Callback<Post>() {
            @Override
            public void onResponse(Call<Post> call, Response<Post> response) {
                if (isDestroyed()) return;
                Post saved = response.body();
                if (response.isSuccessful() && saved != null && post.getId().equals(saved.getId())) {
                    adapter.finishVote(post.getId(), saved);
                    if (selectedSortId != R.id.sortRecent || feedCall != null) {
                        loadPosts();
                    }
                } else {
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
