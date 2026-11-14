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
import com.example.noticepal.databinding.FragmentBookmarksBinding;
import com.example.noticepal.models.Notice;
import com.example.noticepal.utils.Constants;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class BookmarksFragment extends Fragment implements NoticeAdapter.OnNoticeClickListener {

    private FragmentBookmarksBinding binding;
    private NoticeAdapter adapter;
    private List<Notice> bookmarkedNotices = new ArrayList<>();
    private Set<String> bookmarkedNoticeIds = new HashSet<>();

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentBookmarksBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        binding.recyclerViewBookmarks.setLayoutManager(new LinearLayoutManager(requireContext()));
        adapter = new NoticeAdapter(requireContext(), bookmarkedNotices, false, this);
        binding.recyclerViewBookmarks.setAdapter(adapter);

        binding.swipeRefreshLayout.setOnRefreshListener(this::loadBookmarks);

        loadBookmarks();
    }

    public void loadBookmarks() {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) return;

        if (binding != null) binding.progressBar.setVisibility(View.VISIBLE);

        FirebaseFirestore.getInstance()
                .collection(Constants.COLLECTION_BOOKMARKS)
                .whereEqualTo("userId", user.getUid())
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    if (binding == null) return;
                    if (binding.swipeRefreshLayout.isRefreshing()) {
                        binding.swipeRefreshLayout.setRefreshing(false);
                    }

                    List<String> noticeIds = new ArrayList<>();
                    bookmarkedNoticeIds.clear();
                    for (DocumentSnapshot doc : queryDocumentSnapshots) {
                        String noticeId = doc.getString("noticeId");
                        if (noticeId != null) {
                            noticeIds.add(noticeId);
                            bookmarkedNoticeIds.add(noticeId);
                        }
                    }

                    adapter.setBookmarkedNoticeIds(bookmarkedNoticeIds);

                    if (noticeIds.isEmpty()) {
                        binding.progressBar.setVisibility(View.GONE);
                        bookmarkedNotices.clear();
                        adapter.updateNotices(bookmarkedNotices);
                        binding.layoutEmptyState.setVisibility(View.VISIBLE);
                        binding.recyclerViewBookmarks.setVisibility(View.GONE);
                    } else {
                        fetchNoticeDetailsForIds(noticeIds);
                    }
                })
                .addOnFailureListener(e -> {
                    if (binding == null) return;
                    binding.progressBar.setVisibility(View.GONE);
                    if (binding.swipeRefreshLayout.isRefreshing()) {
                        binding.swipeRefreshLayout.setRefreshing(false);
                    }
                    Toast.makeText(requireContext(), "Error fetching bookmarks: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
    }

    private void fetchNoticeDetailsForIds(List<String> noticeIds) {
        bookmarkedNotices.clear();
        final int total = noticeIds.size();
        final int[] completed = {0};

        for (String noticeId : noticeIds) {
            FirebaseFirestore.getInstance()
                    .collection(Constants.COLLECTION_NOTICES)
                    .document(noticeId)
                    .get()
                    .addOnSuccessListener(doc -> {
                        if (doc.exists()) {
                            Notice notice = doc.toObject(Notice.class);
                            if (notice != null) {
                                bookmarkedNotices.add(notice);
                            }
                        }
                        completed[0]++;
                        if (completed[0] >= total) {
                            onAllBookmarksFetched();
                        }
                    })
                    .addOnFailureListener(e -> {
                        completed[0]++;
                        if (completed[0] >= total) {
                            onAllBookmarksFetched();
                        }
                    });
        }
    }

    private void onAllBookmarksFetched() {
        if (binding == null) return;
        binding.progressBar.setVisibility(View.GONE);
        adapter.updateNotices(bookmarkedNotices);

        if (bookmarkedNotices.isEmpty()) {
            binding.layoutEmptyState.setVisibility(View.VISIBLE);
            binding.recyclerViewBookmarks.setVisibility(View.GONE);
        } else {
            binding.layoutEmptyState.setVisibility(View.GONE);
            binding.recyclerViewBookmarks.setVisibility(View.VISIBLE);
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

        FirebaseFirestore.getInstance()
                .collection(Constants.COLLECTION_BOOKMARKS)
                .document(bookmarkDocId)
                .delete()
                .addOnSuccessListener(aVoid -> {
                    bookmarkedNoticeIds.remove(notice.getNoticeId());
                    Toast.makeText(requireContext(), "Removed from bookmarks", Toast.LENGTH_SHORT).show();
                    loadBookmarks();
                });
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
