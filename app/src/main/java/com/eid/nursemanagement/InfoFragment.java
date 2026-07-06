package com.eid.nursemanagement;

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;

import androidx.fragment.app.Fragment;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.Toast;

public class InfoFragment extends Fragment {

    private LinearLayout facebookLayout, whatsappLayout, linkedinLayout, websiteLayout;

    public InfoFragment() {
        // Required empty public constructor
    }

    public static InfoFragment newInstance(String param1, String param2) {
        InfoFragment fragment = new InfoFragment();
        Bundle args = new Bundle();
        args.putString("param1", param1);
        args.putString("param2", param2);
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_info, container, false);

        // ربط العناصر
        facebookLayout = view.findViewById(R.id.facebook_link_layout);
        whatsappLayout = view.findViewById(R.id.whatsapp);
        linkedinLayout = view.findViewById(R.id.linkedin_link_layout);
        websiteLayout = view.findViewById(R.id.website_link_layout);

        // إعداد Click Listeners
        facebookLayout.setOnClickListener(v -> openLink("https://www.facebook.com/mohamed.eid.226979/"));
        whatsappLayout.setOnClickListener(v -> openLink("https://wa.me/201062569857"));
        linkedinLayout.setOnClickListener(v -> openLink("https://www.linkedin.com/in/mohamed-eid-b616621b3/"));
        websiteLayout.setOnClickListener(v -> openLink("https://vercel.com/mohamedeid12345s-projects/mohammed-eid"));

        return view;
    }

    private void openLink(String url) {
        try {
            Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
            startActivity(intent);
        } catch (ActivityNotFoundException e) {
            // يتم تنفيذ هذا الكود إذا لم يجد النظام أي تطبيق لفتح الرابط
            // على سبيل المثال، الضغط على رابط واتساب والجهاز لا يحتوي على واتساب
            Toast.makeText(getContext(), "لا يوجد تطبيق مناسب لفتح هذا الرابط", Toast.LENGTH_SHORT).show();
        }
    }
}
