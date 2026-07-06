package com.eid.nursemanagement;

import android.content.Intent; // Import Intent
import android.os.Bundle;
import android.view.MenuItem;
import android.widget.FrameLayout;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentTransaction;

import com.google.android.material.bottomnavigation.BottomNavigationView;

public class MainActivity extends AppCompatActivity {

    private BottomNavigationView bottomNavigationView;
    private FrameLayout fragmentContainer;

    // Fragments for each tab
    private HomeFragment homeFragment = new HomeFragment();
    private PartsFragment partsFragment = new PartsFragment();

    // private LoginActivity loginFragment = new LoginActivity(); // REMOVE THIS LINE: LoginActivity is an Activity, not a Fragment
    private InfoFragment infoFragment = new InfoFragment(); // Make sure you have this class if you want to use it

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        bottomNavigationView = findViewById(R.id.bottom_navigation);
        fragmentContainer = findViewById(R.id.fragment_container);

        // Set default fragment
        loadFragment(homeFragment);

        bottomNavigationView.setOnItemSelectedListener(new BottomNavigationView.OnItemSelectedListener() {
            @Override
            public boolean onNavigationItemSelected(@NonNull MenuItem item) {
                int itemId = item.getItemId();
                if (itemId == R.id.nav_home) {
                    loadFragment(homeFragment);
                    return true;
                } else if (itemId == R.id.nav_parts) {
                    loadFragment(partsFragment);
                    return true;
                } else if (itemId == R.id.nav_login) {
                    // Start LoginActivity directly
                    Toast.makeText(MainActivity.this, "جارٍ الانتقال إلى صفحة تسجيل الدخول...", Toast.LENGTH_SHORT).show();
                    startActivity(new Intent(MainActivity.this, LoginActivity.class));
                    // Optional: If you want to finish MainActivity so the user cannot go back to it
                    // without logging in again, uncomment the line below.
                    // finish();
                    return true;
                } else if (itemId == R.id.nav_info) {
                    loadFragment(infoFragment); // Make sure InfoFragment class exists
                    return true;
                }
                return false;
            }
        });
    }

    private void loadFragment(Fragment fragment) {
        FragmentTransaction transaction = getSupportFragmentManager().beginTransaction();
        transaction.replace(R.id.fragment_container, fragment);
        transaction.addToBackStack(null); // Optional: if you want to handle back button for fragments
        transaction.commit();
    }
}