package com.example.noticepal.fragments;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import com.example.noticepal.activities.CreateNoticeActivity;
import com.example.noticepal.activities.EditNoticeActivity;
import com.example.noticepal.activities.NoticeDetailsActivity;
import com.example.noticepal.adapters.NoticeAdapter;
import com.example.noticepal.databinding.FragmentAdminHomeBinding;
import com.example.noticepal.models.Notice;
import com.example.noticepal.utils.Constants;
import com.example.noticepal.utils.DateUtils;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;

import java.util.ArrayList;
import java.util.List;

public class AdminHomeFragment extends Fragment implements NoticeAdapter.OnNoticeClickListener {

    private FragmentAdminHomeBinding binding;
    private NoticeAdapter adapter;
    private List<Notice> noticeList = new ArrayList<>();

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentAdminHomeBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        binding.recyclerViewNotices.setLayoutManager(new LinearLayoutManager(requireContext()));
        adapter = new NoticeAdapter(requireContext(), noticeList, true, this);
        binding.recyclerViewNotices.setAdapter(adapter);

        binding.swipeRefreshLayout.setOnRefreshListener(this::loadNotices);
        binding.fabCreateNotice.setOnClickListener(v -> {
            startActivity(new Intent(requireContext(), CreateNoticeActivity.class));
        });

        loadNotices();
    }

    public void loadNotices() {
        if (binding == null) return;
        binding.progressBar.setVisibility(View.VISIBLE);

        FirebaseFirestore.getInstance()
                .collection(Constants.COLLECTION_NOTICES)
                .orderBy("postedDate", Query.Direction.DESCENDING)
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    if (binding == null) return;
                    binding.progressBar.setVisibility(View.GONE);
                    if (binding.swipeRefreshLayout.isRefreshing()) {
                        binding.swipeRefreshLayout.setRefreshing(false);
                    }

                    noticeList.clear();
                    int total = 0;
                    int active = 0;
                    int urgent = 0;

                    for (DocumentSnapshot doc : queryDocumentSnapshots) {
                        Notice notice = doc.toObject(Notice.class);
                        if (notice != null) {
                            noticeList.add(notice);
                            total++;

                            boolean isExpired = DateUtils.isExpired(notice.getExpiryDate());
                            if (!isExpired) active++;

                            if (Constants.PRIORITY_URGENT.equalsIgnoreCase(notice.getPriority())) {
                                urgent++;
                            }
                        }
                    }

                    binding.tvTotalNoticesCount.setText(String.valueOf(total));
                    binding.tvActiveNoticesCount.setText(String.valueOf(active));
                    binding.tvUrgentNoticesCount.setText(String.valueOf(urgent));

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
                    if (binding == null) return;
                    binding.progressBar.setVisibility(View.GONE);
                    if (binding.swipeRefreshLayout.isRefreshing()) {
                        binding.swipeRefreshLayout.setRefreshing(false);
                    }
                    Toast.makeText(requireContext(), "Error fetching notices: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
    }

    @Override
    public void onNoticeClick(Notice notice) {
        Intent intent = new Intent(requireContext(), NoticeDetailsActivity.class);
        intent.putExtra("notice", notice);
        startActivity(intent);
    }

    @Override
    public void onBookmarkClick(Notice notice, boolean isBookmarked) {}

    @Override
    public void onEditClick(Notice notice) {
        Intent intent = new Intent(requireContext(), EditNoticeActivity.class);
        intent.putExtra("notice", notice);
        startActivity(intent);
    }

    @Override
    public void onDeleteClick(Notice notice) {
        new AlertDialog.Builder(requireContext())
                .setTitle("Delete Notice")
                .setMessage("Are you sure you want to delete this notice? This action cannot be undone.")
                .setPositiveButton("Delete", (dialog, which) -> deleteNoticeFromFirestore(notice))
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void deleteNoticeFromFirestore(Notice notice) {
        binding.progressBar.setVisibility(View.VISIBLE);
        FirebaseFirestore.getInstance()
                .collection(Constants.COLLECTION_NOTICES)
                .document(notice.getNoticeId())
                .delete()
                .addOnSuccessListener(aVoid -> {
                    Toast.makeText(requireContext(), "Notice deleted", Toast.LENGTH_SHORT).show();
                    loadNotices();
                })
                .addOnFailureListener(e -> {
                    if (binding != null) binding.progressBar.setVisibility(View.GONE);
                    Toast.makeText(requireContext(), "Failed to delete: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
