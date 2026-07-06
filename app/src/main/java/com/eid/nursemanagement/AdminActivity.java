package com.eid.nursemanagement;

import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.os.Bundle;
import android.text.InputType;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.firestore.CollectionReference;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class AdminActivity extends AppCompatActivity {

    private RecyclerView adminRosterRecyclerView;
    private AdminRosterAdapter adminRosterAdapter;
    private List<Map<String, Object>> currentRosterData;
    private FirebaseFirestore db;
    private Button addNurseToRosterButton, refreshRosterButton, viewHistoryButton, addPartButton, saveAdminChangesButton;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin);

        adminRosterRecyclerView = findViewById(R.id.adminRosterRecyclerView);
        addNurseToRosterButton = findViewById(R.id.addNurseToRosterButton);
        refreshRosterButton = findViewById(R.id.refreshRosterButton);
        viewHistoryButton = findViewById(R.id.viewHistoryButton);
        addPartButton = findViewById(R.id.addPartButton);
        saveAdminChangesButton = findViewById(R.id.saveAdminChangesButton);

        db = FirebaseFirestore.getInstance();
        currentRosterData = new ArrayList<>();
        adminRosterAdapter = new AdminRosterAdapter(currentRosterData);

        adminRosterRecyclerView.setLayoutManager(new LinearLayoutManager(this));
        adminRosterRecyclerView.setAdapter(adminRosterAdapter);

        fetchRosterDataForAdmin();

        addNurseToRosterButton.setOnClickListener(v -> showAddNurseToRosterDialog());
        refreshRosterButton.setOnClickListener(v -> refreshMainRoster());
        viewHistoryButton.setOnClickListener(v -> viewRosterHistory());
        addPartButton.setOnClickListener(v -> startActivity(new Intent(AdminActivity.this, AddPartsActivity.class)));
        saveAdminChangesButton.setOnClickListener(v -> saveAdminChanges());
    }

    private void fetchRosterDataForAdmin() {
        db.collection("roster")
                .orderBy("day_order") // Assuming you have a field like "day_order" (0 for Sat, 1 for Sun, etc.) for consistent sorting
                .get()
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful()) {
                        currentRosterData.clear();
                        for (QueryDocumentSnapshot document : task.getResult()) {
                            Map<String, Object> data = document.getData();
                            data.put("documentId", document.getId()); // Store document ID for updates
                            currentRosterData.add(data);
                        }
                        adminRosterAdapter.notifyDataSetChanged();
                    } else {
                        Toast.makeText(AdminActivity.this, "خطأ في جلب بيانات الروستر: " + task.getException().getMessage(), Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void showAddNurseToRosterDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("إضافة ممرض لجدول الروستر");

        View dialogView = getLayoutInflater().inflate(R.layout.dialog_add_nurse_to_roster, null);
        builder.setView(dialogView);

        EditText nurseNameInput = dialogView.findViewById(R.id.dialogNurseNameInput);
        Spinner daySpinner = dialogView.findViewById(R.id.dialogDaySpinner);

        ArrayAdapter<CharSequence> dayAdapter = ArrayAdapter.createFromResource(this,
                R.array.days_of_week, android.R.layout.simple_spinner_item);
        dayAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        daySpinner.setAdapter(dayAdapter);

        builder.setPositiveButton("إضافة", (dialog, which) -> {
            String nurseName = nurseNameInput.getText().toString().trim();
            String selectedDay = daySpinner.getSelectedItem().toString();

            if (nurseName.isEmpty()) {
                Toast.makeText(AdminActivity.this, "الرجاء إدخال اسم الممرض", Toast.LENGTH_SHORT).show();
                return;
            }

            addNurseToSpecificDayRoster(selectedDay, nurseName);
        });
        builder.setNegativeButton("إلغاء", (dialog, which) -> dialog.cancel());
        builder.show();
    }

    private void addNurseToSpecificDayRoster(String day, String nurseName) {
        // Find the existing roster entry for the selected day
        DocumentReference dayDocRef = db.collection("roster").document(day); // Assuming day name is the document ID

        dayDocRef.get().addOnSuccessListener(documentSnapshot -> {
            if (documentSnapshot.exists()) {
                // Update existing document
                List<String> nurses = (List<String>) documentSnapshot.get("nurses");
                if (nurses == null) {
                    nurses = new ArrayList<>();
                }
                if (!nurses.contains(nurseName)) { // Avoid duplicates
                    nurses.add(nurseName);
                    dayDocRef.update("nurses", nurses)
                            .addOnSuccessListener(aVoid -> {
                                Toast.makeText(AdminActivity.this, "تم إضافة الممرض بنجاح!", Toast.LENGTH_SHORT).show();
                                fetchRosterDataForAdmin(); // Refresh data
                            })
                            .addOnFailureListener(e -> Toast.makeText(AdminActivity.this, "خطأ في التحديث: " + e.getMessage(), Toast.LENGTH_SHORT).show());
                } else {
                    Toast.makeText(AdminActivity.this, "الممرض موجود بالفعل في هذا اليوم.", Toast.LENGTH_SHORT).show();
                }
            } else {
                // Create a new document for the day if it doesn't exist
                List<String> nurses = new ArrayList<>();
                nurses.add(nurseName);
                Map<String, Object> newRosterEntry = new HashMap<>();
                newRosterEntry.put("day", day);
                newRosterEntry.put("nurses", nurses);
                newRosterEntry.put("hours", 24); // Default hours for a new day entry
                newRosterEntry.put("day_order", getDayOrder(day)); // Add day order for sorting

                dayDocRef.set(newRosterEntry)
                        .addOnSuccessListener(aVoid -> {
                            Toast.makeText(AdminActivity.this, "تم إنشاء يوم جديد وإضافة الممرض!", Toast.LENGTH_SHORT).show();
                            fetchRosterDataForAdmin(); // Refresh data
                        })
                        .addOnFailureListener(e -> Toast.makeText(AdminActivity.this, "خطأ في الإنشاء: " + e.getMessage(), Toast.LENGTH_SHORT).show());
            }
        }).addOnFailureListener(e -> Toast.makeText(AdminActivity.this, "خطأ في جلب بيانات اليوم: " + e.getMessage(), Toast.LENGTH_SHORT).show());
    }

    private void refreshMainRoster() {
        // First, archive the current roster
        archiveCurrentRoster();

        // Then, optionally re-fetch data or ensure it's up-to-date
        fetchRosterDataForAdmin(); // This will fetch current data
        Toast.makeText(this, "تم تحديث جدول الروستر الرئيسي وحفظ النسخة القديمة.", Toast.LENGTH_LONG).show();
    }

    private void archiveCurrentRoster() {
        CollectionReference rosterRef = db.collection("roster");
        CollectionReference rosterHistoryRef = db.collection("roster_history");

        rosterRef.get().addOnSuccessListener(queryDocumentSnapshots -> {
            Map<String, Object> historicalRoster = new HashMap<>();
            for (QueryDocumentSnapshot document : queryDocumentSnapshots) {
                historicalRoster.put(document.getId(), document.getData());
            }
            // Add a timestamp to the historical record
            historicalRoster.put("timestamp", com.google.firebase.firestore.FieldValue.serverTimestamp());

            rosterHistoryRef.add(historicalRoster)
                    .addOnSuccessListener(documentReference -> Toast.makeText(AdminActivity.this, "تم أرشفة الروستر بنجاح.", Toast.LENGTH_SHORT).show())
                    .addOnFailureListener(e -> Toast.makeText(AdminActivity.this, "فشل أرشفة الروستر: " + e.getMessage(), Toast.LENGTH_SHORT).show());
        }).addOnFailureListener(e -> Toast.makeText(AdminActivity.this, "فشل جلب الروستر للأرشفة: " + e.getMessage(), Toast.LENGTH_SHORT).show());
    }

    private void viewRosterHistory() {
        // Implement a new activity or dialog to show historical rosters
        // This would involve another RecyclerView and Adapter to display the Map<String, Object> structure
        Toast.makeText(this, "عرض المحفوظات (قيد التنفيذ)", Toast.LENGTH_SHORT).show();
        startActivity(new Intent(AdminActivity.this, RosterHistoryActivity.class));
    }

    private void saveAdminChanges() {
        // Loop through the currentRosterData (which is bound to the adapter) and update Firestore
        // This approach assumes changes are made directly in the adapter's data model and then saved.
        // For cell-by-cell editing, you'd need to track changes within the adapter or use a more reactive approach.
        // For simplicity, let's assume the adapter updates its internal data, and we save all.

        for (Map<String, Object> rosterEntry : currentRosterData) {
            String documentId = (String) rosterEntry.get("documentId");
            if (documentId != null) {
                // Create a new map to avoid modifying the original data which might contain "documentId"
                Map<String, Object> dataToSave = new HashMap<>(rosterEntry);
                dataToSave.remove("documentId"); // Don't save this field to Firestore

                db.collection("roster").document(documentId)
                        .set(dataToSave) // Use set to completely overwrite, or update for specific fields
                        .addOnSuccessListener(aVoid -> Toast.makeText(AdminActivity.this, "تم حفظ التعديلات لـ " + documentId, Toast.LENGTH_SHORT).show())
                        .addOnFailureListener(e -> Toast.makeText(AdminActivity.this, "خطأ في حفظ التعديلات لـ " + documentId + ": " + e.getMessage(), Toast.LENGTH_SHORT).show());
            }
        }
        Toast.makeText(AdminActivity.this, "تم محاولة حفظ جميع التعديلات.", Toast.LENGTH_SHORT).show();
    }

    private int getDayOrder(String dayName) {
        String[] days = getResources().getStringArray(R.array.days_of_week);
        for (int i = 0; i < days.length; i++) {
            if (days[i].equalsIgnoreCase(dayName)) {
                return i;
            }
        }
        return -1; // Should not happen if day names are consistent
    }

    // --- AdminRosterAdapter and ViewHolder ---
    public class AdminRosterAdapter extends RecyclerView.Adapter<AdminRosterAdapter.AdminRosterViewHolder> {

        private List<Map<String, Object>> adminRosterList;

        public AdminRosterAdapter(List<Map<String, Object>> adminRosterList) {
            this.adminRosterList = adminRosterList;
        }

        @NonNull
        @Override
        public AdminRosterViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_roster_admin_row, parent, false);
            return new AdminRosterViewHolder(view);
        }

        @Override
        public void onBindViewHolder(@NonNull AdminRosterViewHolder holder, int position) {
            Map<String, Object> rosterEntry = adminRosterList.get(position);

            String day = (String) rosterEntry.get("day");
            List<String> nurses = (List<String>) rosterEntry.get("nurses");
            Long hours = (Long) rosterEntry.get("hours");

            holder.dayTextView.setText(day);
            holder.nursesEditText.setText(nurses != null ? String.join(", ", nurses) : "");
            holder.hoursEditText.setText(hours != null ? String.valueOf(hours) : "0");

            // Make EditTexts editable and handle updates
            holder.nursesEditText.setOnClickListener(v -> showEditDialog(position, "nurses", holder.nursesEditText.getText().toString()));
            holder.hoursEditText.setOnClickListener(v -> showEditDialog(position, "hours", holder.hoursEditText.getText().toString()));
        }

        @Override
        public int getItemCount() {
            return adminRosterList.size();
        }

        public class AdminRosterViewHolder extends RecyclerView.ViewHolder {
            TextView dayTextView;
            EditText nursesEditText; // Changed to EditText for editing
            EditText hoursEditText;  // Changed to EditText for editing

            public AdminRosterViewHolder(@NonNull View itemView) {
                super(itemView);
                dayTextView = itemView.findViewById(R.id.adminDayTextView);
                nursesEditText = itemView.findViewById(R.id.adminNursesEditText);
                hoursEditText = itemView.findViewById(R.id.adminHoursEditText);

                // Make EditTexts not directly editable but clickable to open dialog
                nursesEditText.setFocusable(false);
                nursesEditText.setClickable(true);
                hoursEditText.setFocusable(false);
                hoursEditText.setClickable(true);
            }
        }

        private void showEditDialog(int position, String fieldName, String currentValue) {
            AlertDialog.Builder builder = new AlertDialog.Builder(AdminActivity.this);
            builder.setTitle("تعديل " + (fieldName.equals("nurses") ? "الممرضين" : "الساعات"));

            final EditText input = new EditText(AdminActivity.this);
            input.setText(currentValue);
            if (fieldName.equals("hours")) {
                input.setInputType(InputType.TYPE_CLASS_NUMBER);
            }
            builder.setView(input);

            builder.setPositiveButton("حفظ", (dialog, which) -> {
                String newValue = input.getText().toString().trim();
                Map<String, Object> entryToUpdate = adminRosterList.get(position);

                if (fieldName.equals("nurses")) {
                    List<String> updatedNurses = Arrays.asList(newValue.split(",\\s*")); // Split by comma and optional space
                    entryToUpdate.put("nurses", updatedNurses);
                } else if (fieldName.equals("hours")) {
                    try {
                        entryToUpdate.put("hours", Long.parseLong(newValue));
                    } catch (NumberFormatException e) {
                        Toast.makeText(AdminActivity.this, "الرجاء إدخال قيمة رقمية للساعات", Toast.LENGTH_SHORT).show();
                    }
                }
                notifyItemChanged(position); // Update the specific item in RecyclerView
            });
            builder.setNegativeButton("إلغاء", (dialog, which) -> dialog.cancel());
            builder.show();
        }
    }
}