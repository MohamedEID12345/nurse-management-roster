package com.eid.nursemanagement;

import android.content.Context;
import android.content.Intent;
import android.net.ConnectivityManager;
import android.net.NetworkInfo;
import android.os.Bundle;
import android.os.Handler;
import android.view.animation.Animation;
import android.view.animation.AnimationUtils;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

public class SplashScreenActivity extends AppCompatActivity {

    private static final int SPLASH_TOTAL_DURATION = 3000; // 3 ثواني

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_splach);

        ImageView logo = findViewById(R.id.hospitalLogo);
        TextView appName = findViewById(R.id.appName);
        TextView supervisor = findViewById(R.id.supervisorName);

        // تحميل الأنيميشنات
        Animation rotateAnim = AnimationUtils.loadAnimation(this, R.anim.rotate_logo);
        Animation slideLeftAnim = AnimationUtils.loadAnimation(this, R.anim.slide_in_left);
        Animation slideRightAnim = AnimationUtils.loadAnimation(this, R.anim.slide_in_right);

        // تشغيل الأنيميشنات
        logo.startAnimation(rotateAnim);
        appName.startAnimation(slideLeftAnim);
        supervisor.startAnimation(slideRightAnim);

        // الانتقال بعد 3 ثوانٍ
        new Handler().postDelayed(() -> {
            if (isConnected()) {
                startActivity(new Intent(SplashScreenActivity.this, MainActivity.class));
            } else {
                startActivity(new Intent(SplashScreenActivity.this, NoInternetActivity.class));
            }
            finish();
        }, SPLASH_TOTAL_DURATION);
    }

    // التحقق من الاتصال بالإنترنت
    private boolean isConnected() {
        ConnectivityManager cm = (ConnectivityManager) getSystemService(Context.CONNECTIVITY_SERVICE);
        if (cm != null) {
            NetworkInfo network = cm.getActiveNetworkInfo();
            return network != null && network.isConnected();
        }
        return false;
    }
}
