package com.eid.nursemanagement;

import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.QuerySnapshot;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class AddPartsActivity extends AppCompatActivity {

    private EditText partNameEditText;
    private EditText partOwnerEditText; // <-- إضافة جديدة
    private Spinner partHoursSpinner;
    private Button savePartButton;
    private RecyclerView partsRecyclerView; // <-- إضافة جديدة
    private PartsAdapter partsAdapter; // <-- إضافة جديدة
    private List<DocumentSnapshot> partsList; // <-- إضافة جديدة
    private FirebaseFirestore db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_parts);

        // تهيئة الواجهات
        partNameEditText = findViewById(R.id.partNameEditText);
        partOwnerEditText = findViewById(R.id.partOwnerEditText); // <-- إضافة جديدة
        partHoursSpinner = findViewById(R.id.partHoursSpinner);
        savePartButton = findViewById(R.id.savePartButton);
        partsRecyclerView = findViewById(R.id.partsRecyclerView); // <-- إضافة جديدة

        db = FirebaseFirestore.getInstance();

        // إعداد Spinner
        setupHoursSpinner();

        // إعداد RecyclerView
        setupRecyclerView();

        savePartButton.setOnClickListener(v -> savePartData());
    }

    @Override
    protected void onResume() {
        super.onResume();
        // جلب البيانات عند العودة إلى الشاشة
        fetchPartsData();
    }

    private void setupHoursSpinner() {
        String[] hoursArray = new String[24];
        for (int i = 0; i < 24; i++) {
            hoursArray[i] = String.valueOf(i + 1);
        }
        ArrayAdapter<String> hoursAdapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item, hoursArray);
        hoursAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        partHoursSpinner.setAdapter(hoursAdapter);
        partHoursSpinner.setSelection(7); // Default to 8 hours
    }

    private void setupRecyclerView() {
        partsList = new ArrayList<>();
        partsAdapter = new PartsAdapter(partsList, this); // استخدام PartsAdapter الخارجي
        partsRecyclerView.setLayoutManager(new LinearLayoutManager(this));
        partsRecyclerView.setAdapter(partsAdapter);
    }

    private void fetchPartsData() {
        db.collection("parts")
                .orderBy("timestamp", Query.Direction.DESCENDING)
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    partsList.clear();
                    partsList.addAll(queryDocumentSnapshots.getDocuments());
                    partsAdapter.notifyDataSetChanged();
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(this, "خطأ في جلب البيانات: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
    }

    private void savePartData() {
        String partName = partNameEditText.getText().toString().trim();
        String ownerName = partOwnerEditText.getText().toString().trim(); // <-- إضافة جديدة
        int partHours = Integer.parseInt(partHoursSpinner.getSelectedItem().toString());

        if (TextUtils.isEmpty(partName)) {
            partNameEditText.setError("الرجاء إدخال اسم الجزئية");
            partNameEditText.requestFocus();
            return;
        }

        if (TextUtils.isEmpty(ownerName)) { // <-- إضافة جديدة
            partOwnerEditText.setError("الرجاء إدخال اسم صاحب الجزئية");
            partOwnerEditText.requestFocus();
            return;
        }

        Map<String, Object> part = new HashMap<>();
        part.put("name", partName);
        part.put("ownerName", ownerName); // <-- إضافة جديدة
        part.put("hours", partHours);
        part.put("timestamp", com.google.firebase.firestore.FieldValue.serverTimestamp());

        db.collection("parts")
                .add(part)
                .addOnSuccessListener(documentReference -> {
                    Toast.makeText(AddPartsActivity.this, "تم حفظ الجزئية بنجاح!", Toast.LENGTH_SHORT).show();
                    // مسح الحقول وتحديث القائمة
                    partNameEditText.setText("");
                    partOwnerEditText.setText(""); // <-- إضافة جديدة
                    partHoursSpinner.setSelection(7); // Reset to default
                    fetchPartsData(); // تحديث القائمة لإظهار الإضافة الجديدة
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(AddPartsActivity.this, "خطأ في حفظ الجزئية: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
    }
}