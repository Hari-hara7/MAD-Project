package com.example.noticepal.adapters;

import android.content.Context;
import android.content.res.ColorStateList;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;
import com.example.noticepal.R;
import com.example.noticepal.databinding.ItemNoticeBinding;
import com.example.noticepal.models.Notice;
import com.example.noticepal.utils.Constants;
import com.example.noticepal.utils.DateUtils;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class NoticeAdapter extends RecyclerView.Adapter<NoticeAdapter.NoticeViewHolder> {

    public interface OnNoticeClickListener {
        void onNoticeClick(Notice notice);
        void onBookmarkClick(Notice notice, boolean isBookmarked);
        void onEditClick(Notice notice);
        void onDeleteClick(Notice notice);
    }

    private final Context context;
    private List<Notice> noticeList;
    private Set<String> bookmarkedNoticeIds = new HashSet<>();
    private boolean isAdmin = false;
    private OnNoticeClickListener listener;

    public NoticeAdapter(Context context, List<Notice> noticeList, boolean isAdmin, OnNoticeClickListener listener) {
        this.context = context;
        this.noticeList = noticeList != null ? noticeList : new ArrayList<>();
        this.isAdmin = isAdmin;
        this.listener = listener;
    }

    public void updateNotices(List<Notice> newNotices) {
        this.noticeList = newNotices != null ? newNotices : new ArrayList<>();
        notifyDataSetChanged();
    }

    public void setBookmarkedNoticeIds(Set<String> bookmarkedNoticeIds) {
        this.bookmarkedNoticeIds = bookmarkedNoticeIds != null ? bookmarkedNoticeIds : new HashSet<>();
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public NoticeViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemNoticeBinding binding = ItemNoticeBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false);
        return new NoticeViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull NoticeViewHolder holder, int position) {
        Notice notice = noticeList.get(position);
        holder.bind(notice);
    }

    @Override
    public int getItemCount() {
        return noticeList.size();
    }

    class NoticeViewHolder extends RecyclerView.ViewHolder {
        private final ItemNoticeBinding binding;

        public NoticeViewHolder(@NonNull ItemNoticeBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        public void bind(Notice notice) {
            binding.tvNoticeTitle.setText(notice.getTitle());
            binding.tvNoticeDescription.setText(notice.getDescription());
            binding.tvCategory.setText(notice.getCategory());
            binding.tvDepartment.setText(notice.getDepartment());
            binding.tvPostedDate.setText("Posted: " + DateUtils.formatTimestamp(notice.getPostedDate()));

            // Priority badge styling
            String priority = notice.getPriority();
            if (priority == null) priority = Constants.PRIORITY_NORMAL;
            binding.tvPriority.setText(priority.toUpperCase());

            switch (priority) {
                case Constants.PRIORITY_URGENT:
                    binding.tvPriority.setBackgroundResource(R.drawable.bg_badge_urgent);
                    binding.tvPriority.setTextColor(ContextCompat.getColor(context, R.color.priority_urgent));
                    break;
                case Constants.PRIORITY_IMPORTANT:
                    binding.tvPriority.setBackgroundResource(R.drawable.bg_badge_important);
                    binding.tvPriority.setTextColor(ContextCompat.getColor(context, R.color.priority_important));
                    break;
                case Constants.PRIORITY_NORMAL:
                default:
                    binding.tvPriority.setBackgroundResource(R.drawable.bg_badge_normal);
                    binding.tvPriority.setTextColor(ContextCompat.getColor(context, R.color.priority_normal));
                    break;
            }

            // Expiry date formatting
            String expiry = notice.getExpiryDate();
            if (expiry != null && !expiry.isEmpty()) {
                boolean expired = DateUtils.isExpired(expiry);
                if (expired) {
                    binding.tvExpiryDate.setText("Expired");
                    binding.tvExpiryDate.setTextColor(ContextCompat.getColor(context, R.color.priority_urgent));
                } else {
                    binding.tvExpiryDate.setText("Expires: " + DateUtils.formatDisplayDate(expiry));
                    binding.tvExpiryDate.setTextColor(ContextCompat.getColor(context, R.color.text_secondary));
                }
            } else {
                binding.tvExpiryDate.setText("No Expiry");
                binding.tvExpiryDate.setTextColor(ContextCompat.getColor(context, R.color.text_hint));
            }

            // Admin Actions vs Student Bookmark Button
            if (isAdmin) {
                binding.btnBookmark.setVisibility(View.GONE);
                binding.layoutAdminActions.setVisibility(View.VISIBLE);

                binding.btnEditNotice.setOnClickListener(v -> {
                    if (listener != null) listener.onEditClick(notice);
                });

                binding.btnDeleteNotice.setOnClickListener(v -> {
                    if (listener != null) listener.onDeleteClick(notice);
                });
            } else {
                binding.layoutAdminActions.setVisibility(View.GONE);
                binding.btnBookmark.setVisibility(View.VISIBLE);

                boolean isBookmarked = bookmarkedNoticeIds.contains(notice.getNoticeId());
                binding.btnBookmark.setImageResource(isBookmarked ?
                        R.drawable.ic_bookmark_filled : R.drawable.ic_bookmark);

                binding.btnBookmark.setOnClickListener(v -> {
                    if (listener != null) {
                        listener.onBookmarkClick(notice, isBookmarked);
                    }
                });
            }

            // Card Click Listener -> Notice Details
            binding.getRoot().setOnClickListener(v -> {
                if (listener != null) {
                    listener.onNoticeClick(notice);
                }
            });
        }
    }
}
