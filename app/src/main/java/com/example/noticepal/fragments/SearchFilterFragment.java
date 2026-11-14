package com.example.noticepal.fragments;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import com.example.noticepal.activities.NoticeDetailsActivity;
import com.example.noticepal.adapters.NoticeAdapter;
import com.example.noticepal.databinding.FragmentSearchFilterBinding;
import com.example.noticepal.models.Bookmark;
import com.example.noticepal.models.Notice;
import com.example.noticepal.utils.Constants;
import com.example.noticepal.utils.DateUtils;
import com.example.noticepal.utils.SharedPrefManager;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public class SearchFilterFragment extends Fragment implements NoticeAdapter.OnNoticeClickListener {

    private FragmentSearchFilterBinding binding;
    private NoticeAdapter adapter;
    private List<Notice> allNotices = new ArrayList<>();
    private List<Notice> filteredNotices = new ArrayList<>();
    private Set<String> bookmarkedNoticeIds = new HashSet<>();
    private SharedPrefManager prefManager;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentSearchFilterBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        prefManager = new SharedPrefManager(requireContext());

        binding.recyclerViewNotices.setLayoutManager(new LinearLayoutManager(requireContext()));
        boolean isAdmin = Constants.ROLE_ADMIN.equalsIgnoreCase(prefManager.getUserRole());
        adapter = new NoticeAdapter(requireContext(), filteredNotices, isAdmin, this);
        binding.recyclerViewNotices.setAdapter(adapter);

        setupSpinners();
        setupSearchTextWatcher();

        fetchUserBookmarks();
        fetchAllNotices();
    }

    private void setupSpinners() {
        ArrayAdapter<String> catAdapter = new ArrayAdapter<>(requireContext(),
                android.R.layout.simple_spinner_item, Constants.SEARCH_CATEGORIES);
        catAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        binding.spinnerCategory.setAdapter(catAdapter);

        ArrayAdapter<String> prioAdapter = new ArrayAdapter<>(requireContext(),
                android.R.layout.simple_spinner_item, Constants.SEARCH_PRIORITIES);
        prioAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        binding.spinnerPriority.setAdapter(prioAdapter);

        ArrayAdapter<String> deptAdapter = new ArrayAdapter<>(requireContext(),
                android.R.layout.simple_spinner_item, Constants.DEPARTMENTS);
        deptAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        binding.spinnerDepartment.setAdapter(deptAdapter);

        AdapterView.OnItemSelectedListener filterListener = new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                applyFilters();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {}
        };

        binding.spinnerCategory.setOnItemSelectedListener(filterListener);
        binding.spinnerPriority.setOnItemSelectedListener(filterListener);
        binding.spinnerDepartment.setOnItemSelectedListener(filterListener);
    }

    private void setupSearchTextWatcher() {
        binding.etSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                applyFilters();
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });
    }

    private void fetchUserBookmarks() {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) return;

        FirebaseFirestore.getInstance()
                .collection(Constants.COLLECTION_BOOKMARKS)
                .whereEqualTo("userId", user.getUid())
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    bookmarkedNoticeIds.clear();
                    for (DocumentSnapshot doc : queryDocumentSnapshots) {
                        String noticeId = doc.getString("noticeId");
                        if (noticeId != null) bookmarkedNoticeIds.add(noticeId);
                    }
                    if (adapter != null) {
                        adapter.setBookmarkedNoticeIds(bookmarkedNoticeIds);
                    }
                });
    }

    private void fetchAllNotices() {
        binding.progressBar.setVisibility(View.VISIBLE);

        FirebaseFirestore.getInstance()
                .collection(Constants.COLLECTION_NOTICES)
                .orderBy("postedDate", Query.Direction.DESCENDING)
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    if (binding == null) return;
                    binding.progressBar.setVisibility(View.GONE);

                    allNotices.clear();
                    for (DocumentSnapshot doc : queryDocumentSnapshots) {
                        Notice notice = doc.toObject(Notice.class);
                        if (notice != null && !DateUtils.isExpired(notice.getExpiryDate())) {
                            allNotices.add(notice);
                        }
                    }

                    applyFilters();
                })
                .addOnFailureListener(e -> {
                    if (binding == null) return;
                    binding.progressBar.setVisibility(View.GONE);
                    Toast.makeText(requireContext(), "Error: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
    }

    private void applyFilters() {
        if (binding == null) return;

        String query = binding.etSearch.getText() != null ?
                binding.etSearch.getText().toString().trim().toLowerCase(Locale.getDefault()) : "";

        String selectedCategory = binding.spinnerCategory.getSelectedItem() != null ?
                binding.spinnerCategory.getSelectedItem().toString() : Constants.SEARCH_CATEGORIES[0];

        String selectedPriority = binding.spinnerPriority.getSelectedItem() != null ?
                binding.spinnerPriority.getSelectedItem().toString() : Constants.SEARCH_PRIORITIES[0];

        String selectedDept = binding.spinnerDepartment.getSelectedItem() != null ?
                binding.spinnerDepartment.getSelectedItem().toString() : Constants.DEPARTMENTS[0];

        filteredNotices.clear();

        for (Notice notice : allNotices) {
            // Text Search Match (Title or Description)
            boolean matchesQuery = query.isEmpty() ||
                    (notice.getTitle() != null && notice.getTitle().toLowerCase(Locale.getDefault()).contains(query)) ||
                    (notice.getDescription() != null && notice.getDescription().toLowerCase(Locale.getDefault()).contains(query));

            // Category Match
            boolean matchesCategory = "All Categories".equalsIgnoreCase(selectedCategory) ||
                    (notice.getCategory() != null && notice.getCategory().equalsIgnoreCase(selectedCategory));

            // Priority Match
            boolean matchesPriority = "All Priorities".equalsIgnoreCase(selectedPriority) ||
                    (notice.getPriority() != null && notice.getPriority().equalsIgnoreCase(selectedPriority));

            // Department Match
            boolean matchesDept = Constants.DEPT_ALL.equalsIgnoreCase(selectedDept) ||
                    (notice.getDepartment() != null && (Constants.DEPT_ALL.equalsIgnoreCase(notice.getDepartment()) || notice.getDepartment().equalsIgnoreCase(selectedDept)));

            if (matchesQuery && matchesCategory && matchesPriority && matchesDept) {
                filteredNotices.add(notice);
            }
        }

        adapter.updateNotices(filteredNotices);

        if (filteredNotices.isEmpty()) {
            binding.layoutEmptyState.setVisibility(View.VISIBLE);
            binding.recyclerViewNotices.setVisibility(View.GONE);
        } else {
            binding.layoutEmptyState.setVisibility(View.GONE);
            binding.recyclerViewNotices.setVisibility(View.VISIBLE);
        }
    }

    @Override
    public void onNoticeClick(Notice notice) {
        Intent intent = new Intent(requireContext(), NoticeDetailsActivity.class);
        intent.putExtra("notice", notice);
        startActivity(intent);
    }

    @Override
    public void onBookmarkClick(Notice notice, boolean isBookmarked) {
        FirebaseUser currentUser = FirebaseAuth.getInstance().getCurrentUser();
        if (currentUser == null) return;

        String bookmarkDocId = currentUser.getUid() + "_" + notice.getNoticeId();

        if (isBookmarked) {
            FirebaseFirestore.getInstance()
                    .collection(Constants.COLLECTION_BOOKMARKS)
                    .document(bookmarkDocId)
                    .delete()
                    .addOnSuccessListener(aVoid -> {
                        bookmarkedNoticeIds.remove(notice.getNoticeId());
                        adapter.setBookmarkedNoticeIds(bookmarkedNoticeIds);
                        Toast.makeText(requireContext(), "Removed bookmark", Toast.LENGTH_SHORT).show();
                    });
        } else {
            Bookmark bookmark = new Bookmark(bookmarkDocId, currentUser.getUid(), notice.getNoticeId(), System.currentTimeMillis());
            FirebaseFirestore.getInstance()
                    .collection(Constants.COLLECTION_BOOKMARKS)
                    .document(bookmarkDocId)
                    .set(bookmark)
                    .addOnSuccessListener(aVoid -> {
                        bookmarkedNoticeIds.add(notice.getNoticeId());
                        adapter.setBookmarkedNoticeIds(bookmarkedNoticeIds);
                        Toast.makeText(requireContext(), "Saved to bookmarks!", Toast.LENGTH_SHORT).show();
                    });
        }
    }

    @Override
    public void onEditClick(Notice notice) {}

    @Override
    public void onDeleteClick(Notice notice) {}

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
