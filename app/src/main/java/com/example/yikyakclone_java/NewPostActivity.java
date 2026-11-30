package com.example.yikyakclone_java;

import androidx.appcompat.app.AppCompatActivity;
import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;

public class NewPostActivity extends AppCompatActivity {

    private static final int MAX_CHARS = 256;

    // set up the composer and connect the Back, Send, and text-change actions.
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_new_post);

        EditText etContent = findViewById(R.id.etPostContent);
        TextView tvCharCount = findViewById(R.id.tvCharCount);
        ImageButton btnBack = findViewById(R.id.btnBack);
        ImageButton btnSend = findViewById(R.id.btnSend);

        // close the composer without returning a draft.
        btnBack.setOnClickListener(v -> finish());

        // update the character count as the user types. The layout limits input to 256.
        etContent.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                tvCharCount.setText(s.length() + " / 256 chars");
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });

        // check the draft, then return it to MainActivity for submission.
        btnSend.setOnClickListener(v -> {
            // trim spaces from both ends so a draft made of only spaces is treated as empty.
            String content = etContent.getText().toString().trim();
            if (content.isEmpty()) {
                Toast.makeText(this, "Post can't be empty!", Toast.LENGTH_SHORT).show();
                return;
            }

            // return the text under the same key that MainActivity reads.
            Intent result = new Intent();
            result.putExtra("postContent", content);
            setResult(RESULT_OK, result);
            finish(); // close the composer so MainActivity receives the result.
        });
    }
}