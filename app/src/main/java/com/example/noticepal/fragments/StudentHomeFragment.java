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
import androidx.recyclerview.widget.LinearLayoutManager;
import com.example.noticepal.activities.NoticeDetailsActivity;
import com.example.noticepal.adapters.NoticeAdapter;
import com.example.noticepal.databinding.FragmentStudentHomeBinding;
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
import java.util.Set;

public class StudentHomeFragment extends Fragment implements NoticeAdapter.OnNoticeClickListener {

    private FragmentStudentHomeBinding binding;
    private NoticeAdapter adapter;
    private List<Notice> noticeList = new ArrayList<>();
    private Set<String> bookmarkedNoticeIds = new HashSet<>();
    private SharedPrefManager prefManager;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentStudentHomeBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        prefManager = new SharedPrefManager(requireContext());

        String userName = prefManager.getUserName();
        String dept = prefManager.getUserDepartment();

        binding.tvWelcomeUser.setText("Welcome, " + (userName.isEmpty() ? "Student" : userName));
        binding.tvUserDeptBadge.setText("Department: " + dept);

        binding.recyclerViewNotices.setLayoutManager(new LinearLayoutManager(requireContext()));
        adapter = new NoticeAdapter(requireContext(), noticeList, false, this);
        binding.recyclerViewNotices.setAdapter(adapter);

        binding.swipeRefreshLayout.setOnRefreshListener(this::loadData);

        loadData();
    }

    public void loadData() {
        fetchUserBookmarks();
        fetchNotices();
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

    private void fetchNotices() {
        binding.progressBar.setVisibility(View.VISIBLE);
        String studentDept = prefManager.getUserDepartment();

        FirebaseFirestore.getInstance()
                .collection(Constants.COLLECTION_NOTICES)
                .orderBy("postedDate", Query.Direction.DESCENDING)
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    binding.progressBar.setVisibility(View.GONE);
                    if (binding.swipeRefreshLayout.isRefreshing()) {
                        binding.swipeRefreshLayout.setRefreshing(false);
                    }

                    noticeList.clear();
                    for (DocumentSnapshot doc : queryDocumentSnapshots) {
                        Notice notice = doc.toObject(Notice.class);
                        if (notice != null) {
                            // Filter by active status / non-expired
                            if (DateUtils.isExpired(notice.getExpiryDate())) {
                                continue;
                            }

                            // Filter by department match or All Departments
                            String noticeDept = notice.getDepartment();
                            if (Constants.DEPT_ALL.equalsIgnoreCase(noticeDept) ||
                                    studentDept.equalsIgnoreCase(noticeDept)) {
                                noticeList.add(notice);
                            }
                        }
                    }

                    adapter.updateNotices(noticeList);

                    if (noticeList.isEmpty()) {
                        binding.layoutEmptyState.setVisibility(View.VISIBLE);
                        binding.recyclerViewNotices.setVisibility(View.GONE);
                    } else {
                        binding.layoutEmptyState.setVisibility(View.GONE);
                        binding.recyclerViewNotices.setVisibility(View.VISIBLE);
                    }
                })
                .addOnFailureListener(e -> {
                    binding.progressBar.setVisibility(View.GONE);
                    if (binding.swipeRefreshLayout.isRefreshing()) {
                        binding.swipeRefreshLayout.setRefreshing(false);
                    }
                    Toast.makeText(requireContext(), "Error loading notices: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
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
