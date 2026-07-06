package com.eid.nursemanagement;

import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.firestore.FirebaseFirestore;
import java.util.HashMap;
import java.util.Map;

public class NurseActivity extends AppCompatActivity {

    private EditText nurseNameEditText;
    private Spinner daySpinner;
    private Spinner hoursSpinner;
    private Button saveNurseDataButton;
    private FirebaseFirestore db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_nurse);

        nurseNameEditText = findViewById(R.id.nurseNameEditText);
        daySpinner = findViewById(R.id.daySpinner);
        hoursSpinner = findViewById(R.id.hoursSpinner);
        saveNurseDataButton = findViewById(R.id.saveNurseDataButton);

        db = FirebaseFirestore.getInstance();

        // Populate Day Spinner
        ArrayAdapter<CharSequence> dayAdapter = ArrayAdapter.createFromResource(this,
                R.array.days_of_week, android.R.layout.simple_spinner_item);
        dayAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        daySpinner.setAdapter(dayAdapter);

        // Populate Hours Spinner (24 as default, allow change)
        String[] hoursArray = new String[24];
        for (int i = 0; i < 24; i++) {
            hoursArray[i] = String.valueOf(i + 1); // From 1 to 24 hours
        }
        ArrayAdapter<String> hoursAdapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item, hoursArray);
        hoursAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        hoursSpinner.setAdapter(hoursAdapter);
        hoursSpinner.setSelection(23); // Set 24 hours as default (index 23 for value 24)

        saveNurseDataButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                saveNurseData();
            }
        });
    }

    private void saveNurseData() {
        String nurseName = nurseNameEditText.getText().toString().trim();
        String selectedDay = daySpinner.getSelectedItem().toString();
        int selectedHours = Integer.parseInt(hoursSpinner.getSelectedItem().toString());

        if (nurseName.isEmpty()) {
            Toast.makeText(this, "الرجاء إدخال اسم الممرض", Toast.LENGTH_SHORT).show();
            return;
        }

        Map<String, Object> nurseShift = new HashMap<>();
        nurseShift.put("nurseName", nurseName);
        nurseShift.put("day", selectedDay);
        nurseShift.put("hours", selectedHours);
        nurseShift.put("timestamp", com.google.firebase.firestore.FieldValue.serverTimestamp()); // To track when it was added

        db.collection("nurse_shifts")
                .add(nurseShift)
                .addOnSuccessListener(documentReference -> {
                    Toast.makeText(NurseActivity.this, "تم حفظ بيانات الممرض بنجاح!", Toast.LENGTH_SHORT).show();
                    // Optional: Clear fields after saving
                    nurseNameEditText.setText("");
                    daySpinner.setSelection(0);
                    hoursSpinner.setSelection(23);
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(NurseActivity.this, "خطأ في حفظ البيانات: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
    }
}