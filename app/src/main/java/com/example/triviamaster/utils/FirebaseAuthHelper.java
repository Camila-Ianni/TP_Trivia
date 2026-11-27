package com.example.triviamaster.utils;

import android.content.Context;
import android.content.Intent;
import com.google.android.gms.auth.api.signin.GoogleSignIn;
import com.google.android.gms.auth.api.signin.GoogleSignInAccount;
import com.google.android.gms.auth.api.signin.GoogleSignInClient;
import com.google.android.gms.auth.api.signin.GoogleSignInOptions;
import com.google.android.gms.common.api.ApiException;
import com.google.android.gms.tasks.Task;
import com.google.firebase.FirebaseApp;
import com.google.firebase.auth.AuthCredential;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.auth.GoogleAuthProvider;

public final class FirebaseAuthHelper {

    public interface AuthCallback {
        void onSuccess(String email, String displayName);
        void onError(String message);
    }

    private FirebaseAuthHelper() {
    }

    public static boolean isFirebaseConfigured(Context context) {
        if (context == null) {
            return false;
        }
        try {
            if (FirebaseApp.getApps(context).isEmpty()) {
                FirebaseApp.initializeApp(context);
            }
            int webClientIdRes = context.getResources().getIdentifier(
                    "default_web_client_id", "string", context.getPackageName());
            if (webClientIdRes == 0) {
                return false;
            }
            String webClientId = context.getString(webClientIdRes);
            return webClientId != null && !webClientId.trim().isEmpty() && !FirebaseApp.getApps(context).isEmpty();
        } catch (Exception e) {
            return false;
        }
    }

    public static Intent getGoogleSignInIntent(Context context) {
        int webClientIdRes = context.getResources().getIdentifier(
                "default_web_client_id", "string", context.getPackageName());
        String webClientId = webClientIdRes != 0 ? context.getString(webClientIdRes) : "";
        GoogleSignInOptions gso = new GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
                .requestIdToken(webClientId)
                .requestEmail()
                .build();
        GoogleSignInClient client = GoogleSignIn.getClient(context, gso);
        return client.getSignInIntent();
    }

    public static void handleGoogleSignInResult(Context context, Intent data, AuthCallback callback) {
        Task<GoogleSignInAccount> task = GoogleSignIn.getSignedInAccountFromIntent(data);
        try {
            GoogleSignInAccount account = task.getResult(ApiException.class);
            if (account == null || account.getIdToken() == null) {
                callback.onError("No Google ID token returned");
                return;
            }
            AuthCredential credential = GoogleAuthProvider.getCredential(account.getIdToken(), null);
            FirebaseAuth auth = FirebaseAuth.getInstance();
            auth.signInWithCredential(credential)
                    .addOnCompleteListener(authTask -> {
                        if (authTask.isSuccessful()) {
                            FirebaseUser user = auth.getCurrentUser();
                            String email = user != null && user.getEmail() != null
                                    ? user.getEmail()
                                    : (account.getEmail() != null ? account.getEmail() : "");
                            String name = user != null && user.getDisplayName() != null
                                    ? user.getDisplayName()
                                    : (account.getDisplayName() != null ? account.getDisplayName() : "Jugador");
                            callback.onSuccess(email, name);
                        } else {
                            String msg = authTask.getException() != null
                                    ? authTask.getException().getMessage()
                                    : "Firebase auth failed";
                            callback.onError(msg);
                        }
                    });
        } catch (ApiException e) {
            callback.onError("Google Sign-In error (" + e.getStatusCode() + ")");
        }
    }

    public static void signOut(Context context) {
        try {
            if (!FirebaseApp.getApps(context).isEmpty()) {
                FirebaseAuth.getInstance().signOut();
            }
        } catch (Exception ignored) {
        }
        try {
            GoogleSignInOptions gso = new GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
                    .requestEmail()
                    .build();
            GoogleSignIn.getClient(context, gso).signOut();
        } catch (Exception ignored) {
        }
    }
}
