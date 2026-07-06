package com.eid.nursemanagement;

import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.GridView;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.SetOptions;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

public class AdminMonthlyRosterActivity extends AppCompatActivity {

    private RecyclerView monthlyRosterRecyclerView;
    private MonthlyNurseScheduleAdapter scheduleAdapter;
    private Map<String, Object> currentMonthRosterData;
    private Calendar currentCalendar;
    private TextView currentMonthYearTextView;
    private Button addNurseScheduleButton, saveMonthlyRosterButton, addPartButton, notesButton;
    private FirebaseFirestore db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin_monthly_roster);

        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle("تكوين الروستر الشهري");
        }
        monthlyRosterRecyclerView = findViewById(R.id.monthlyRosterRecyclerView);
        currentMonthYearTextView = findViewById(R.id.currentMonthYearTextView);
        addNurseScheduleButton = findViewById(R.id.addNurseScheduleButton);
        saveMonthlyRosterButton = findViewById(R.id.saveMonthlyRosterButton);
        addPartButton = findViewById(R.id.addPartButton);
        notesButton = findViewById(R.id.notesButton);
        ImageButton prevMonthButton = findViewById(R.id.prevMonthButton);
        ImageButton nextMonthButton = findViewById(R.id.nextMonthButton);

        db = FirebaseFirestore.getInstance();
        currentCalendar = Calendar.getInstance();
        currentMonthRosterData = new HashMap<>();
        scheduleAdapter = new MonthlyNurseScheduleAdapter(new ArrayList<>());

        monthlyRosterRecyclerView.setLayoutManager(new LinearLayoutManager(this));
        monthlyRosterRecyclerView.setAdapter(scheduleAdapter);

        updateMonthYearDisplay();
        fetchMonthlyRoster();

        prevMonthButton.setOnClickListener(v -> {
            currentCalendar.add(Calendar.MONTH, -1);
            updateMonthYearDisplay();
            fetchMonthlyRoster();
        });

        nextMonthButton.setOnClickListener(v -> {
            currentCalendar.add(Calendar.MONTH, 1);
            updateMonthYearDisplay();
            fetchMonthlyRoster();
        });

        addNurseScheduleButton.setOnClickListener(v -> showAddNurseScheduleDialog(null));
        saveMonthlyRosterButton.setOnClickListener(v -> saveMonthlyRoster());
        addPartButton.setOnClickListener(v -> startActivity(new Intent(AdminMonthlyRosterActivity.this, AddPartsActivity.class)));
        notesButton.setOnClickListener(v -> startActivity(new Intent(AdminMonthlyRosterActivity.this, NotesActivity.class)));
    }
    // --- إضافة الدوال اللازمة للتعامل مع القائمة ---
    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.admin_menu, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (item.getItemId() == R.id.action_logout) {
            logoutUser();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    private void logoutUser() {
        // مسح بيانات تسجيل الدخول من SharedPreferences
        SharedPreferences sharedPreferences = getSharedPreferences(LoginActivity.PREFS_NAME, Context.MODE_PRIVATE);
        SharedPreferences.Editor editor = sharedPreferences.edit();
        editor.clear(); // مسح كل البيانات المحفوظة (isLoggedIn, userRole)
        editor.apply();

        // إنشاء Intent للعودة إلى شاشة تسجيل الدخول
        Intent intent = new Intent(AdminMonthlyRosterActivity.this, LoginActivity.class);
        // هذه الأعلام تضمن مسح كل الأنشطة السابقة من المكدس
        // بحيث لا يمكن للمستخدم العودة بالضغط على زر الرجوع
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish(); // إغلاق النشاط الحالي
    }
    private void updateMonthYearDisplay() {
        SimpleDateFormat sdf = new SimpleDateFormat("MMMM yyyy", new Locale("ar"));
        currentMonthYearTextView.setText(sdf.format(currentCalendar.getTime()));
    }

    private String getMonthDocumentId() {
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM", Locale.US);
        return sdf.format(currentCalendar.getTime());
    }

    private void fetchMonthlyRoster() {
        String docId = getMonthDocumentId();
        db.collection("roster").document(docId).get()
                .addOnSuccessListener(documentSnapshot -> {
                    currentMonthRosterData = new HashMap<>();
                    currentMonthRosterData.put("nurses_schedule", new HashMap<String, Object>());

                    if (documentSnapshot.exists()) {
                        currentMonthRosterData.putAll(documentSnapshot.getData());
                        if (currentMonthRosterData.get("nurses_schedule") == null) {
                            currentMonthRosterData.put("nurses_schedule", new HashMap<String, Object>());
                        }

                        Map<String, Object> nursesSchedule = (Map<String, Object>) currentMonthRosterData.get("nurses_schedule");
                        List<Map<String, Object>> nurseScheduleList = new ArrayList<>();
                        for (Map.Entry<String, Object> entry : nursesSchedule.entrySet()) {
                            Map<String, Object> nurseEntry = (Map<String, Object>) entry.getValue();
                            nurseEntry.put("nurseName", entry.getKey());
                            nurseScheduleList.add(nurseEntry);
                        }
                        Collections.sort(nurseScheduleList, (m1, m2) -> ((String) m1.get("nurseName")).compareTo((String) m2.get("nurseName")));
                        scheduleAdapter.updateData(nurseScheduleList);
                    } else {
                        scheduleAdapter.updateData(new ArrayList<>());
                        Toast.makeText(this, "لا يوجد روستر لهذا الشهر. يمكنك إضافته.", Toast.LENGTH_SHORT).show();
                    }
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(this, "خطأ في جلب الروستر الشهري: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                    currentMonthRosterData = new HashMap<>();
                    currentMonthRosterData.put("nurses_schedule", new HashMap<String, Object>());
                    scheduleAdapter.updateData(new ArrayList<>());
                });
    }

    private void showAddNurseScheduleDialog(Map<String, Object> nurseToEdit) {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle(nurseToEdit == null ? "إضافة جدول ممرض" : "تعديل جدول ممرض");

        View dialogView = getLayoutInflater().inflate(R.layout.dialog_add_nurse_schedule, null);
        builder.setView(dialogView);

        EditText nurseNameInput = dialogView.findViewById(R.id.dialogNurseNameInput);
        EditText hoursPerShiftInput = dialogView.findViewById(R.id.hoursPerShiftInput);
        GridView daysGridView = dialogView.findViewById(R.id.daysGridView);

        // *** FIX: Initialize as List<Long> ***
        List<Long> selectedMonthlyDays = new ArrayList<>();

        if (nurseToEdit != null) {
            nurseNameInput.setText((String) nurseToEdit.get("nurseName"));
            nurseNameInput.setEnabled(false);

            // *** FIX: Cast to List<Long> directly ***
            if (nurseToEdit.get("monthly_days") != null) {
                selectedMonthlyDays = (List<Long>) nurseToEdit.get("monthly_days");
            }

            Long currentHours = (Long) nurseToEdit.get("hours_per_shift");
            hoursPerShiftInput.setText(currentHours != null ? String.valueOf(currentHours) : "24");
        } else {
            hoursPerShiftInput.setText("24");
        }

        // Now correctly passes List<Long> to the adapter
        final CalendarDaysAdapter calendarAdapter = new CalendarDaysAdapter(this, currentCalendar, selectedMonthlyDays);
        daysGridView.setAdapter(calendarAdapter);
        daysGridView.setOnItemClickListener((parent, view, position, id) -> {
            calendarAdapter.toggleSelection(position);
        });

        builder.setPositiveButton("حفظ", (dialog, which) -> {
            String nurseName = nurseNameInput.getText().toString().trim();
            String hoursText = hoursPerShiftInput.getText().toString().trim();

            if (nurseName.isEmpty()) {
                Toast.makeText(AdminMonthlyRosterActivity.this, "الرجاء إدخال اسم الممرض", Toast.LENGTH_SHORT).show();
                return;
            }
            if (hoursText.isEmpty()) {
                Toast.makeText(AdminMonthlyRosterActivity.this, "الرجاء إدخال عدد الساعات للشيفت.", Toast.LENGTH_SHORT).show();
                return;
            }
            Long hoursPerShift;
            try {
                hoursPerShift = Long.parseLong(hoursText);
                if (hoursPerShift <= 0) {
                    Toast.makeText(AdminMonthlyRosterActivity.this, "عدد الساعات يجب أن يكون أكبر من صفر.", Toast.LENGTH_SHORT).show();
                    return;
                }
            } catch (NumberFormatException e) {
                Toast.makeText(AdminMonthlyRosterActivity.this, "الرجاء إدخال عدد صحيح للساعات.", Toast.LENGTH_SHORT).show();
                return;
            }

            Map<String, Object> nursesScheduleMap = (Map<String, Object>) currentMonthRosterData.get("nurses_schedule");
            if (nurseToEdit == null && nursesScheduleMap.containsKey(nurseName)) {
                Toast.makeText(AdminMonthlyRosterActivity.this, "ممرض بهذا الاسم موجود بالفعل.", Toast.LENGTH_LONG).show();
                return;
            }

            Map<String, Object> nurseScheduleEntry = new HashMap<>();
            // The adapter now returns List<Long>, which is correct for Firestore and local use
            nurseScheduleEntry.put("monthly_days", calendarAdapter.getSelectedDaysAsList());
            nurseScheduleEntry.put("hours_per_shift", hoursPerShift);

            nursesScheduleMap.put(nurseName, nurseScheduleEntry);

            List<Map<String, Object>> updatedNurseList = new ArrayList<>();
            for (Map.Entry<String, Object> entry : nursesScheduleMap.entrySet()) {
                Map<String, Object> nurseData = (Map<String, Object>) entry.getValue();
                nurseData.put("nurseName", entry.getKey());
                updatedNurseList.add(nurseData);
            }
            Collections.sort(updatedNurseList, (m1, m2) -> ((String) m1.get("nurseName")).compareTo((String) m2.get("nurseName")));
            scheduleAdapter.updateData(updatedNurseList);

            Toast.makeText(AdminMonthlyRosterActivity.this, "تم إضافة/تعديل الممرض بنجاح! (الرجاء حفظ الروستر الشهري)", Toast.LENGTH_LONG).show();
            dialog.dismiss();
        });
        builder.setNegativeButton("إلغاء", (dialog, which) -> dialog.cancel());
        builder.show();
    }

    private void saveMonthlyRoster() {
        // This method should be fine as it is.
        String docId = getMonthDocumentId();
        Map<String, Object> dataToSave = new HashMap<>();
        Calendar tempCalendarForDates = (Calendar) currentCalendar.clone();

        tempCalendarForDates.set(Calendar.DAY_OF_MONTH, 1);
        dataToSave.put("startDate", new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(tempCalendarForDates.getTime()));
        tempCalendarForDates.set(Calendar.DAY_OF_MONTH, tempCalendarForDates.getActualMaximum(Calendar.DAY_OF_MONTH));
        dataToSave.put("endDate", new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(tempCalendarForDates.getTime()));

        dataToSave.put("month", currentCalendar.get(Calendar.MONTH) + 1);
        dataToSave.put("year", currentCalendar.get(Calendar.YEAR));
        dataToSave.put("lastModified", FieldValue.serverTimestamp());

        Map<String, Object> nursesSchedule = (Map<String, Object>) currentMonthRosterData.get("nurses_schedule");
        if (nursesSchedule == null) {
            nursesSchedule = new HashMap<>();
        }

        Map<String, Object> cleanedNursesSchedule = new HashMap<>();
        for(Map.Entry<String, Object> entry : nursesSchedule.entrySet()) {
            Map<String, Object> nurseData = new HashMap<>((Map<String, Object>) entry.getValue());
            nurseData.remove("nurseName");
            nurseData.remove("weekly_days");
            cleanedNursesSchedule.put(entry.getKey(), nurseData);
        }

        dataToSave.put("nurses_schedule", cleanedNursesSchedule);

        db.collection("roster").document(docId)
                .set(dataToSave, SetOptions.merge())
                .addOnSuccessListener(aVoid -> {
                    Toast.makeText(AdminMonthlyRosterActivity.this, "تم حفظ الروستر الشهري بنجاح!", Toast.LENGTH_SHORT).show();
                    fetchMonthlyRoster();
                })
                .addOnFailureListener(e -> Toast.makeText(AdminMonthlyRosterActivity.this, "خطأ في حفظ الروستر: " + e.getMessage(), Toast.LENGTH_SHORT).show());
    }

    public class MonthlyNurseScheduleAdapter extends RecyclerView.Adapter<MonthlyNurseScheduleAdapter.ViewHolder> {
        private List<Map<String, Object>> nurseSchedules;

        public MonthlyNurseScheduleAdapter(List<Map<String, Object>> nurseSchedules) {
            this.nurseSchedules = nurseSchedules;
        }

        public void updateData(List<Map<String, Object>> newSchedules) {
            this.nurseSchedules.clear();
            this.nurseSchedules.addAll(newSchedules);
            notifyDataSetChanged();
        }

        @NonNull
        @Override
        public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_monthly_roster_row, parent, false);
            return new ViewHolder(view);
        }

        @Override
        public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
            Map<String, Object> nurseSchedule = nurseSchedules.get(position);
            // ... الكود الحالي لتعيين البيانات يبقى كما هو ...
            String nurseName = (String) nurseSchedule.get("nurseName");
            Long hoursPerShift = (Long) nurseSchedule.get("hours_per_shift");
            List<Long> monthlyDays = (List<Long>) nurseSchedule.get("monthly_days");
            String daysText;
            if (monthlyDays != null && !monthlyDays.isEmpty()) {
                daysText = monthlyDays.stream()
                        .sorted()
                        .map(String::valueOf)
                        .collect(Collectors.joining(", "));
            } else {
                daysText = "لا يوجد أيام عمل";
            }
            holder.monthlyDaysTextView.setText(daysText);
            holder.nurseNameTextView.setText(nurseName);
            holder.hoursPerShiftTextView.setText(hoursPerShift != null ? hoursPerShift + " ساعة/شيفت" : "غير محدد");


            // *** التغيير هنا: بدلاً من فتح التعديل مباشرة، افتح مربع حوار الخيارات ***
            holder.itemView.setOnClickListener(v -> showEditOrDeleteDialog(nurseSchedule));
        }
// في AdminMonthlyRosterActivity.java

        // دالة جديدة لإظهار خيارات التعديل أو الحذف
        private void showEditOrDeleteDialog(final Map<String, Object> nurseSchedule) {
            AlertDialog.Builder builder = new AlertDialog.Builder(AdminMonthlyRosterActivity.this);
            builder.setTitle("اختر إجراء");
            builder.setItems(new CharSequence[]{"تعديل", "حذف"}, (dialog, which) -> {
                switch (which) {
                    case 0: // تعديل
                        // استدعاء دالة التعديل الحالية
                        showAddNurseScheduleDialog(nurseSchedule);
                        break;
                    case 1: // حذف
                        // استدعاء دالة تأكيد الحذف
                        confirmDeleteNurse(nurseSchedule);
                        break;
                }
            });
            builder.create().show();
        }

        // دالة جديدة لتأكيد الحذف
        private void confirmDeleteNurse(final Map<String, Object> nurseSchedule) {
            new AlertDialog.Builder(AdminMonthlyRosterActivity.this)
                    .setTitle("تأكيد الحذف")
                    .setMessage("هل أنت متأكد من أنك تريد حذف الممرض \"" + nurseSchedule.get("nurseName") + "\"؟")
                    .setPositiveButton("نعم", (dialog, which) -> {
                        // تنفيذ الحذف من البيانات المحلية
                        String nurseNameToDelete = (String) nurseSchedule.get("nurseName");
                        Map<String, Object> nursesScheduleMap = (Map<String, Object>) currentMonthRosterData.get("nurses_schedule");
                        if (nursesScheduleMap != null) {
                            nursesScheduleMap.remove(nurseNameToDelete);
                        }

                        // إعادة بناء القائمة وتحديث الـ Adapter
                        List<Map<String, Object>> updatedNurseList = new ArrayList<>();
                        for (Map.Entry<String, Object> entry : nursesScheduleMap.entrySet()) {
                            Map<String, Object> nurseData = (Map<String, Object>) entry.getValue();
                            nurseData.put("nurseName", entry.getKey());
                            updatedNurseList.add(nurseData);
                        }
                        Collections.sort(updatedNurseList, (m1, m2) -> ((String) m1.get("nurseName")).compareTo((String) m2.get("nurseName")));
                        scheduleAdapter.updateData(updatedNurseList);

                        Toast.makeText(AdminMonthlyRosterActivity.this, "تم حذف الممرض. اضغط على 'حفظ الروستر' لتثبيت التغييرات.", Toast.LENGTH_LONG).show();
                    })
                    .setNegativeButton("لا", null)
                    .show();
        }
        @Override
        public int getItemCount() {
            return nurseSchedules.size();
        }

        public class ViewHolder extends RecyclerView.ViewHolder {
            TextView nurseNameTextView;
            TextView monthlyDaysTextView;
            TextView hoursPerShiftTextView;

            public ViewHolder(@NonNull View itemView) {
                super(itemView);
                nurseNameTextView = itemView.findViewById(R.id.monthlyNurseNameTextView);
                // Ensure this ID matches your layout file
                monthlyDaysTextView = itemView.findViewById(R.id.monthlyDaysTextView);
                hoursPerShiftTextView = itemView.findViewById(R.id.monthlyHoursPerShiftTextView);
            }
        }
    }
}