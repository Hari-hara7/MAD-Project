package com.example.noticepal.activities;

import android.content.Intent;
import android.os.Bundle;
import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;
import com.example.noticepal.R;
import com.example.noticepal.databinding.ActivityAdminDashboardBinding;
import com.example.noticepal.fragments.AdminHomeFragment;
import com.example.noticepal.fragments.ProfileFragment;

public class AdminDashboardActivity extends AppCompatActivity {

    private ActivityAdminDashboardBinding binding;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityAdminDashboardBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        if (savedInstanceState == null) {
            loadFragment(new AdminHomeFragment(), "Admin Dashboard");
        }

        binding.bottomNavigation.setOnItemSelectedListener(item -> {
            int itemId = item.getItemId();
            if (itemId == R.id.nav_admin_dashboard) {
                loadFragment(new AdminHomeFragment(), "Admin Dashboard");
                return true;
            } else if (itemId == R.id.nav_create_notice) {
                startActivity(new Intent(AdminDashboardActivity.this, CreateNoticeActivity.class));
                return false; // Keep selected tab on current or reset
            } else if (itemId == R.id.nav_profile) {
                loadFragment(new ProfileFragment(), "Admin Profile");
                return true;
            }
            return false;
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Refresh fragment if currently on AdminHomeFragment
        Fragment currentFragment = getSupportFragmentManager().findFragmentById(R.id.fragmentContainer);
        if (currentFragment instanceof AdminHomeFragment) {
            ((AdminHomeFragment) currentFragment).loadNotices();
        }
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
