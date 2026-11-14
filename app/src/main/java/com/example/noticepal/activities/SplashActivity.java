package com.example.noticepal.activities;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.example.noticepal.databinding.ActivitySplashBinding;
import com.example.noticepal.utils.Constants;
import com.example.noticepal.utils.SharedPrefManager;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;

public class SplashActivity extends AppCompatActivity {

    private SharedPrefManager prefManager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        ActivitySplashBinding binding = ActivitySplashBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        prefManager = new SharedPrefManager(this);

        new Handler(Looper.getMainLooper()).postDelayed(this::checkUserSession, 1500);
    }

    private void checkUserSession() {
        FirebaseUser currentUser = FirebaseAuth.getInstance().getCurrentUser();
        if (currentUser == null) {
            startActivity(new Intent(SplashActivity.this, LoginActivity.class));
            finish();
        } else {
            // Fetch role from Firestore
            FirebaseFirestore.getInstance()
                    .collection(Constants.COLLECTION_USERS)
                    .document(currentUser.getUid())
                    .get()
                    .addOnSuccessListener(documentSnapshot -> {
                        if (documentSnapshot.exists()) {
                            String role = documentSnapshot.getString("role");
                            String department = documentSnapshot.getString("department");
                            String name = documentSnapshot.getString("name");

                            if (role == null) role = Constants.ROLE_STUDENT;
                            if (department == null) department = Constants.DEPT_ALL;
                            if (name == null) name = "";

                            prefManager.saveUserSession(role, department, name);

                            if (Constants.ROLE_ADMIN.equalsIgnoreCase(role)) {
                                startActivity(new Intent(SplashActivity.this, AdminDashboardActivity.class));
                            } else {
                                startActivity(new Intent(SplashActivity.this, StudentDashboardActivity.class));
                            }
                        } else {
                            // Document missing, default to Login
                            startActivity(new Intent(SplashActivity.this, LoginActivity.class));
                        }
                        finish();
                    })
                    .addOnFailureListener(e -> {
                        Toast.makeText(SplashActivity.this, "Session error: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                        startActivity(new Intent(SplashActivity.this, LoginActivity.class));
                        finish();
                    });
        }
    }
}
