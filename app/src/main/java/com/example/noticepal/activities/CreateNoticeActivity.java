package com.example.noticepal.activities;

import android.app.DatePickerDialog;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.example.noticepal.R;
import com.example.noticepal.databinding.ActivityCreateNoticeBinding;
import com.example.noticepal.models.Notice;
import com.example.noticepal.utils.Constants;
import com.example.noticepal.utils.SharedPrefManager;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.Calendar;
import java.util.Locale;

public class CreateNoticeActivity extends AppCompatActivity {

    private ActivityCreateNoticeBinding binding;
    private String selectedExpiryDate = "";
    private SharedPrefManager prefManager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityCreateNoticeBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        prefManager = new SharedPrefManager(this);

        binding.toolbar.setNavigationOnClickListener(v -> finish());

        // Category Spinner
        ArrayAdapter<String> catAdapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item, Constants.CATEGORIES);
        catAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        binding.spinnerCategory.setAdapter(catAdapter);

        // Department Spinner
        ArrayAdapter<String> deptAdapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item, Constants.DEPARTMENTS);
        deptAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        binding.spinnerDepartment.setAdapter(deptAdapter);

        binding.btnSelectExpiryDate.setOnClickListener(v -> showDatePicker());
        binding.btnPublishNotice.setOnClickListener(v -> publishNotice());
    }

    private void showDatePicker() {
        Calendar calendar = Calendar.getInstance();
        int year = calendar.get(Calendar.YEAR);
        int month = calendar.get(Calendar.MONTH);
        int day = calendar.get(Calendar.DAY_OF_MONTH);

        DatePickerDialog datePickerDialog = new DatePickerDialog(this,
                (view, year1, monthOfYear, dayOfMonth) -> {
                    selectedExpiryDate = String.format(Locale.getDefault(), "%04d-%02d-%02d", year1, monthOfYear + 1, dayOfMonth);
                    binding.tvSelectedExpiryDate.setText(selectedExpiryDate);
                }, year, month, day);
        datePickerDialog.getDatePicker().setMinDate(System.currentTimeMillis() - 1000);
        datePickerDialog.show();
    }

    private void publishNotice() {
        String title = binding.etTitle.getText() != null ? binding.etTitle.getText().toString().trim() : "";
        String description = binding.etDescription.getText() != null ? binding.etDescription.getText().toString().trim() : "";
        String category = binding.spinnerCategory.getSelectedItem() != null ? binding.spinnerCategory.getSelectedItem().toString() : Constants.CATEGORIES[0];
        String department = binding.spinnerDepartment.getSelectedItem() != null ? binding.spinnerDepartment.getSelectedItem().toString() : Constants.DEPARTMENTS[0];

        String priority = Constants.PRIORITY_NORMAL;
        int checkedId = binding.rgPriority.getCheckedRadioButtonId();
        if (checkedId == R.id.rbImportant) {
            priority = Constants.PRIORITY_IMPORTANT;
        } else if (checkedId == R.id.rbUrgent) {
            priority = Constants.PRIORITY_URGENT;
        }

        if (TextUtils.isEmpty(title)) {
            binding.tilTitle.setError("Title is required");
            return;
        } else {
            binding.tilTitle.setError(null);
        }

        if (TextUtils.isEmpty(description)) {
            binding.tilDescription.setError("Description is required");
            return;
        } else {
            binding.tilDescription.setError(null);
        }

        showLoading(true);

        FirebaseUser currentUser = FirebaseAuth.getInstance().getCurrentUser();
        String postedBy = prefManager.getUserName();
        if (TextUtils.isEmpty(postedBy) && currentUser != null) {
            postedBy = currentUser.getEmail();
        }
        String postedById = currentUser != null ? currentUser.getUid() : "";

        DocumentReference docRef = FirebaseFirestore.getInstance()
                .collection(Constants.COLLECTION_NOTICES)
                .document();

        String noticeId = docRef.getId();
        Notice notice = new Notice(
                noticeId,
                title,
                description,
                category,
                department,
                priority,
                postedBy,
                postedById,
                System.currentTimeMillis(),
                selectedExpiryDate,
                "ACTIVE"
        );

        docRef.set(notice)
                .addOnSuccessListener(aVoid -> {
                    showLoading(false);
                    Toast.makeText(CreateNoticeActivity.this, "Notice published successfully!", Toast.LENGTH_SHORT).show();
                    finish();
                })
                .addOnFailureListener(e -> {
                    showLoading(false);
                    Toast.makeText(CreateNoticeActivity.this, "Failed to publish notice: " + e.getMessage(), Toast.LENGTH_LONG).show();
                });
    }

    private void showLoading(boolean isLoading) {
        binding.progressBar.setVisibility(isLoading ? View.VISIBLE : View.GONE);
        binding.btnPublishNotice.setEnabled(!isLoading);
    }
}
