package com.example.yikyakclone_java;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.UUID;

// Manage the anonymous voter ID stored in this app's local preferences.
public final class VoteIdentity {
    private static final String PREFERENCES_NAME = "myhonors_vote_identity";
    private static final String KEY_VOTER_ID = "voter_id";

    // private constructor to prevent instantiation, new  VoteIdentity();
    private VoteIdentity() {
    }

    // read the saved ID so the server can recognize the same voter across app launches.
    public static String get(Context context) {
        SharedPreferences preferences = context.getApplicationContext()
                .getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE);
        String voterId = preferences.getString(KEY_VOTER_ID, null);
        // generate and save a UUID the first time there is no stored voter ID.
        if (voterId == null) {
            voterId = UUID.randomUUID().toString();
            preferences.edit().putString(KEY_VOTER_ID, voterId).apply();
        }
        return voterId;
    }
}