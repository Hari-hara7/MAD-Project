package com.example.noticepal.activities;

import android.os.Bundle;
import android.view.View;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import com.example.noticepal.R;
import com.example.noticepal.databinding.ActivityNoticeDetailsBinding;
import com.example.noticepal.models.Bookmark;
import com.example.noticepal.models.Notice;
import com.example.noticepal.utils.Constants;
import com.example.noticepal.utils.DateUtils;
import com.example.noticepal.utils.SharedPrefManager;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;

public class NoticeDetailsActivity extends AppCompatActivity {

    private ActivityNoticeDetailsBinding binding;
    private Notice notice;
    private boolean isBookmarked = false;
    private String bookmarkDocId = "";
    private SharedPrefManager prefManager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityNoticeDetailsBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        prefManager = new SharedPrefManager(this);

        notice = (Notice) getIntent().getSerializableExtra("notice");
        if (notice == null) {
            Toast.makeText(this, "Notice details not found", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        binding.toolbar.setNavigationOnClickListener(v -> finish());

        displayNoticeDetails();
        checkBookmarkStatus();

        binding.btnBookmark.setOnClickListener(v -> toggleBookmark());
    }

    private void displayNoticeDetails() {
        binding.tvTitle.setText(notice.getTitle());
        binding.tvDescription.setText(notice.getDescription());
        binding.tvCategory.setText(notice.getCategory());
        binding.tvDepartment.setText(notice.getDepartment());
        binding.tvPostedBy.setText("Posted By: " + (notice.getPostedBy() != null ? notice.getPostedBy() : "Admin"));
        binding.tvPostedDate.setText("Publication Date: " + DateUtils.formatTimestamp(notice.getPostedDate()));

        String priority = notice.getPriority() != null ? notice.getPriority() : Constants.PRIORITY_NORMAL;
        binding.tvPriority.setText(priority.toUpperCase());

        switch (priority) {
            case Constants.PRIORITY_URGENT:
                binding.tvPriority.setBackgroundResource(R.drawable.bg_badge_urgent);
                binding.tvPriority.setTextColor(ContextCompat.getColor(this, R.color.priority_urgent));
                break;
            case Constants.PRIORITY_IMPORTANT:
                binding.tvPriority.setBackgroundResource(R.drawable.bg_badge_important);
                binding.tvPriority.setTextColor(ContextCompat.getColor(this, R.color.priority_important));
                break;
            case Constants.PRIORITY_NORMAL:
            default:
                binding.tvPriority.setBackgroundResource(R.drawable.bg_badge_normal);
                binding.tvPriority.setTextColor(ContextCompat.getColor(this, R.color.priority_normal));
                break;
        }

        String expiry = notice.getExpiryDate();
        if (expiry != null && !expiry.isEmpty()) {
            boolean expired = DateUtils.isExpired(expiry);
            if (expired) {
                binding.tvExpiryDate.setText("Expiry Status: EXPIRED");
                binding.tvExpiryDate.setTextColor(ContextCompat.getColor(this, R.color.priority_urgent));
            } else {
                binding.tvExpiryDate.setText("Expiry Date: " + DateUtils.formatDisplayDate(expiry));
                binding.tvExpiryDate.setTextColor(ContextCompat.getColor(this, R.color.text_secondary));
            }
        } else {
            binding.tvExpiryDate.setText("Expiry Status: No Expiry");
        }

        // Hide bookmark button for admin users
        if (Constants.ROLE_ADMIN.equalsIgnoreCase(prefManager.getUserRole())) {
            binding.btnBookmark.setVisibility(View.GONE);
        }
    }

    private void checkBookmarkStatus() {
        FirebaseUser currentUser = FirebaseAuth.getInstance().getCurrentUser();
        if (currentUser == null) return;

        bookmarkDocId = currentUser.getUid() + "_" + notice.getNoticeId();

        FirebaseFirestore.getInstance()
                .collection(Constants.COLLECTION_BOOKMARKS)
                .document(bookmarkDocId)
                .get()
                .addOnSuccessListener(documentSnapshot -> {
                    isBookmarked = documentSnapshot.exists();
                    updateBookmarkIcon();
                });
    }

    private void toggleBookmark() {
        FirebaseUser currentUser = FirebaseAuth.getInstance().getCurrentUser();
        if (currentUser == null) {
            Toast.makeText(this, "Please log in to bookmark notices", Toast.LENGTH_SHORT).show();
            return;
        }

        if (isBookmarked) {
            // Remove bookmark
            FirebaseFirestore.getInstance()
                    .collection(Constants.COLLECTION_BOOKMARKS)
                    .document(bookmarkDocId)
                    .delete()
                    .addOnSuccessListener(aVoid -> {
                        isBookmarked = false;
                        updateBookmarkIcon();
                        Toast.makeText(NoticeDetailsActivity.this, "Removed from bookmarks", Toast.LENGTH_SHORT).show();
                    });
        } else {
            // Add bookmark
            Bookmark bookmark = new Bookmark(bookmarkDocId, currentUser.getUid(), notice.getNoticeId(), System.currentTimeMillis());
            FirebaseFirestore.getInstance()
                    .collection(Constants.COLLECTION_BOOKMARKS)
                    .document(bookmarkDocId)
                    .set(bookmark)
                    .addOnSuccessListener(aVoid -> {
                        isBookmarked = true;
                        updateBookmarkIcon();
                        Toast.makeText(NoticeDetailsActivity.this, "Saved to bookmarks!", Toast.LENGTH_SHORT).show();
                    });
        }
    }

    private void updateBookmarkIcon() {
        binding.btnBookmark.setImageResource(isBookmarked ?
                R.drawable.ic_bookmark_filled : R.drawable.ic_bookmark);
    }
}
