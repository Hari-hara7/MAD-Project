package com.example.noticepal.activities;

import android.app.DatePickerDialog;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.example.noticepal.R;
import com.example.noticepal.databinding.ActivityEditNoticeBinding;
import com.example.noticepal.models.Notice;
import com.example.noticepal.utils.Constants;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.Calendar;
import java.util.Locale;

public class EditNoticeActivity extends AppCompatActivity {

    private ActivityEditNoticeBinding binding;
    private Notice notice;
    private String selectedExpiryDate = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityEditNoticeBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        notice = (Notice) getIntent().getSerializableExtra("notice");
        if (notice == null) {
            Toast.makeText(this, "Error: Notice data missing", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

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

        populateFields();

        binding.btnSelectExpiryDate.setOnClickListener(v -> showDatePicker());
        binding.btnUpdateNotice.setOnClickListener(v -> updateNotice());
    }

    private void populateFields() {
        binding.etTitle.setText(notice.getTitle());
        binding.etDescription.setText(notice.getDescription());

        // Set Category Spinner
        for (int i = 0; i < Constants.CATEGORIES.length; i++) {
            if (Constants.CATEGORIES[i].equalsIgnoreCase(notice.getCategory())) {
                binding.spinnerCategory.setSelection(i);
                break;
            }
        }

        // Set Department Spinner
        for (int i = 0; i < Constants.DEPARTMENTS.length; i++) {
            if (Constants.DEPARTMENTS[i].equalsIgnoreCase(notice.getDepartment())) {
                binding.spinnerDepartment.setSelection(i);
                break;
            }
        }

        // Set Priority
        String priority = notice.getPriority();
        if (Constants.PRIORITY_URGENT.equalsIgnoreCase(priority)) {
            binding.rbUrgent.setChecked(true);
        } else if (Constants.PRIORITY_IMPORTANT.equalsIgnoreCase(priority)) {
            binding.rbImportant.setChecked(true);
        } else {
            binding.rbNormal.setChecked(true);
        }

        // Set Expiry Date
        selectedExpiryDate = notice.getExpiryDate() != null ? notice.getExpiryDate() : "";
        binding.tvSelectedExpiryDate.setText(selectedExpiryDate.isEmpty() ? "No Expiry Date Selected" : selectedExpiryDate);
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
        datePickerDialog.show();
    }

    private void updateNotice() {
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
        }

        if (TextUtils.isEmpty(description)) {
            binding.tilDescription.setError("Description is required");
            return;
        }

        showLoading(true);

        notice.setTitle(title);
        notice.setDescription(description);
        notice.setCategory(category);
        notice.setDepartment(department);
        notice.setPriority(priority);
        notice.setExpiryDate(selectedExpiryDate);

        FirebaseFirestore.getInstance()
                .collection(Constants.COLLECTION_NOTICES)
                .document(notice.getNoticeId())
                .set(notice)
                .addOnSuccessListener(aVoid -> {
                    showLoading(false);
                    Toast.makeText(EditNoticeActivity.this, "Notice updated successfully!", Toast.LENGTH_SHORT).show();
                    finish();
                })
                .addOnFailureListener(e -> {
                    showLoading(false);
                    Toast.makeText(EditNoticeActivity.this, "Failed to update notice: " + e.getMessage(), Toast.LENGTH_LONG).show();
                });
    }

    private void showLoading(boolean isLoading) {
        binding.progressBar.setVisibility(isLoading ? View.VISIBLE : View.GONE);
        binding.btnUpdateNotice.setEnabled(!isLoading);
    }
}
