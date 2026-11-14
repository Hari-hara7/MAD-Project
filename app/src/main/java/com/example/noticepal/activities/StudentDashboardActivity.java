package com.example.noticepal.activities;

import android.os.Bundle;
import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;
import com.example.noticepal.R;
import com.example.noticepal.databinding.ActivityStudentDashboardBinding;
import com.example.noticepal.fragments.BookmarksFragment;
import com.example.noticepal.fragments.ProfileFragment;
import com.example.noticepal.fragments.SearchFilterFragment;
import com.example.noticepal.fragments.StudentHomeFragment;

public class StudentDashboardActivity extends AppCompatActivity {

    private ActivityStudentDashboardBinding binding;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityStudentDashboardBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        // Default to Home Fragment
        if (savedInstanceState == null) {
            loadFragment(new StudentHomeFragment(), "Notice Board");
        }

        binding.bottomNavigation.setOnItemSelectedListener(item -> {
            int itemId = item.getItemId();
            if (itemId == R.id.nav_home) {
                loadFragment(new StudentHomeFragment(), "Notice Board");
                return true;
            } else if (itemId == R.id.nav_search) {
                loadFragment(new SearchFilterFragment(), "Search & Filter");
                return true;
            } else if (itemId == R.id.nav_bookmarks) {
                loadFragment(new BookmarksFragment(), "Bookmarked Notices");
                return true;
            } else if (itemId == R.id.nav_profile) {
                loadFragment(new ProfileFragment(), "My Profile");
                return true;
            }
            return false;
        });
    }

    private void loadFragment(Fragment fragment, String title) {
        if (binding.toolbar != null) {
            binding.toolbar.setTitle(title);
        }
        getSupportFragmentManager().beginTransaction()
                .replace(R.id.fragmentContainer, fragment)
                .commit();
    }
}
