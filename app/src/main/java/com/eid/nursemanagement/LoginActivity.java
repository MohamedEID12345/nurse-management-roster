package com.eid.nursemanagement;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FirebaseFirestore;

public class LoginActivity extends AppCompatActivity {

    private EditText usernameEditText;
    private EditText passwordEditText;
    private Button loginButton;
    private FirebaseFirestore db;

    // تعريف ثوابت لـ SharedPreferences لتجنب الأخطاء الإملائية
    public static final String PREFS_NAME = "UserPrefs";
    public static final String KEY_IS_LOGGED_IN = "isLoggedIn";
    public static final String KEY_USER_ROLE = "userRole";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // --- الخطوة 1: التحقق من حالة تسجيل الدخول قبل عرض الواجهة ---
        if (isUserLoggedIn()) {
            redirectToAppropriateActivity();
            return; // إنهاء دالة onCreate مبكرًا لتجنب عرض واجهة تسجيل الدخول
        }

        // إذا لم يكن المستخدم مسجل دخوله، استمر في عرض واجهة تسجيل الدخول
        setContentView(R.layout.activity_login);

        usernameEditText = findViewById(R.id.usernameEditText);
        passwordEditText = findViewById(R.id.passwordEditText);
        loginButton = findViewById(R.id.loginButton);

        db = FirebaseFirestore.getInstance();

        loginButton.setOnClickListener(v -> {
            String username = usernameEditText.getText().toString().trim();
            String password = passwordEditText.getText().toString().trim();

            if (username.isEmpty() || password.isEmpty()) {
                Toast.makeText(LoginActivity.this, "الرجاء إدخال اسم المستخدم وكلمة المرور", Toast.LENGTH_SHORT).show();
                return;
            }

            authenticateUser(username, password);
        });
    }

    private void authenticateUser(String username, String password) {
        DocumentReference docRef = db.collection("users").document(username);
        docRef.get().addOnSuccessListener(documentSnapshot -> {
            if (documentSnapshot.exists()) {
                String storedPassword = documentSnapshot.getString("Pass");
                String userType = documentSnapshot.getString("Role"); // "admin" or "nurse"

                if (storedPassword != null && storedPassword.equals(password)) {
                    Toast.makeText(LoginActivity.this, "تم تسجيل الدخول بنجاح", Toast.LENGTH_SHORT).show();

                    // --- الخطوة 2: حفظ حالة تسجيل الدخول ونوع المستخدم ---
                    saveLoginState(true, userType);

                    // توجيه المستخدم إلى الشاشة المناسبة
                    redirectToAppropriateActivity();

                } else {
                    Toast.makeText(LoginActivity.this, "كلمة مرور خاطئة", Toast.LENGTH_SHORT).show();
                }
            } else {
                Toast.makeText(LoginActivity.this, "اسم مستخدم غير موجود", Toast.LENGTH_SHORT).show();
            }
        }).addOnFailureListener(e -> {
            Toast.makeText(LoginActivity.this, "خطأ في الاتصال بقاعدة البيانات: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        });
    }

    // دالة لحفظ حالة تسجيل الدخول
    private void saveLoginState(boolean isLoggedIn, String userRole) {
        SharedPreferences sharedPreferences = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        SharedPreferences.Editor editor = sharedPreferences.edit();
        editor.putBoolean(KEY_IS_LOGGED_IN, isLoggedIn);
        editor.putString(KEY_USER_ROLE, userRole);
        editor.apply(); // الحفظ بشكل غير متزامن
    }

    // دالة للتحقق من حالة تسجيل الدخول
    private boolean isUserLoggedIn() {
        SharedPreferences sharedPreferences = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        return sharedPreferences.getBoolean(KEY_IS_LOGGED_IN, false);
    }

    // دالة لتوجيه المستخدم إلى الشاشة الصحيحة
    private void redirectToAppropriateActivity() {
        SharedPreferences sharedPreferences = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        String userType = sharedPreferences.getString(KEY_USER_ROLE, null);

        if ("admin".equals(userType)) {
            startActivity(new Intent(LoginActivity.this, AdminMonthlyRosterActivity.class));
        } else if ("nurse".equals(userType)) {
            startActivity(new Intent(LoginActivity.this, NurseActivity.class));
        } else {
            // حالة غير متوقعة، ربما يتم إرجاع المستخدم إلى تسجيل الدخول
            // هذا لا يجب أن يحدث إذا تم الحفظ بشكل صحيح
            setContentView(R.layout.activity_login); // عرض تسجيل الدخول كحل بديل
            return;
        }
        finish(); // إغلاق شاشة تسجيل الدخول بعد التوجيه
    }
}