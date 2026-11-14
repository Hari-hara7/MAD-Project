package com.example.noticepal.fragments;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import com.example.noticepal.activities.LoginActivity;
import com.example.noticepal.databinding.FragmentProfileBinding;
import com.example.noticepal.utils.Constants;
import com.example.noticepal.utils.DateUtils;
import com.example.noticepal.utils.SharedPrefManager;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;

public class ProfileFragment extends Fragment {

    private FragmentProfileBinding binding;
    private SharedPrefManager prefManager;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentProfileBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        prefManager = new SharedPrefManager(requireContext());

        loadUserProfile();

        binding.btnLogout.setOnClickListener(v -> logoutUser());
    }

    private void loadUserProfile() {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) return;

        // Prefill from SharedPrefs first
        binding.tvProfileName.setText(prefManager.getUserName().isEmpty() ? "User" : prefManager.getUserName());
        binding.tvProfileEmail.setText(user.getEmail() != null ? user.getEmail() : "N/A");
        binding.tvProfileDepartment.setText(prefManager.getUserDepartment());
        binding.tvProfileRole.setText(prefManager.getUserRole().toUpperCase());

        // Fetch fresh details from Firestore
        FirebaseFirestore.getInstance()
                .collection(Constants.COLLECTION_USERS)
                .document(user.getUid())
                .get()
                .addOnSuccessListener(doc -> {
                    if (binding == null) return;
                    if (doc.exists()) {
                        String name = doc.getString("name");
                        String email = doc.getString("email");
                        String dept = doc.getString("department");
                        String role = doc.getString("role");
                        Long createdAt = doc.getLong("createdAt");

                        if (name != null) binding.tvProfileName.setText(name);
                        if (email != null) binding.tvProfileEmail.setText(email);
                        if (dept != null) binding.tvProfileDepartment.setText(dept);
                        if (role != null) binding.tvProfileRole.setText(role.toUpperCase());

                        if (createdAt != null && createdAt > 0) {
                            binding.tvProfileJoinedDate.setText(DateUtils.formatTimestamp(createdAt));
                        } else {
                            binding.tvProfileJoinedDate.setText("N/A");
                        }

                        if (role != null && dept != null && name != null) {
                            prefManager.saveUserSession(role, dept, name);
                        }
                    }
                })
                .addOnFailureListener(e -> {
                    if (binding != null) {
                        Toast.makeText(requireContext(), "Error fetching profile: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void logoutUser() {
        FirebaseAuth.getInstance().signOut();
        prefManager.clearSession();

        Toast.makeText(requireContext(), "Logged out successfully", Toast.LENGTH_SHORT).show();

        Intent intent = new Intent(requireContext(), LoginActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        if (getActivity() != null) {
            getActivity().finish();
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
