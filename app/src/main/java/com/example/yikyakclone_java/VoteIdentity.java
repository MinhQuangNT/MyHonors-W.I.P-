package com.example.yikyakclone_java;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.UUID;

public final class VoteIdentity {
    private static final String PREFERENCES_NAME = "myhonors_vote_identity";
    private static final String KEY_VOTER_ID = "voter_id";

    private VoteIdentity() {
    }

    public static String get(Context context) {
        SharedPreferences preferences = context.getApplicationContext()
                .getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE);
        String voterId = preferences.getString(KEY_VOTER_ID, null);
        if (voterId == null) {
            voterId = UUID.randomUUID().toString();
            preferences.edit().putString(KEY_VOTER_ID, voterId).apply();
        }
        return voterId;
    }
}