package com.eid.nursemanagement;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.Timestamp;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class RosterHistoryActivity extends AppCompatActivity {

    private RecyclerView historyRecyclerView;
    private RosterHistoryAdapter historyAdapter;
    private List<Map<String, Object>> historicalRosters;
    private FirebaseFirestore db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_roster_history);

        historyRecyclerView = findViewById(R.id.historyRecyclerView);
        db = FirebaseFirestore.getInstance();
        historicalRosters = new ArrayList<>();
        historyAdapter = new RosterHistoryAdapter(historicalRosters);

        historyRecyclerView.setLayoutManager(new LinearLayoutManager(this));
        historyRecyclerView.setAdapter(historyAdapter);

        fetchRosterHistory();
    }

    private void fetchRosterHistory() {
        db.collection("roster_history")
                .orderBy("timestamp", com.google.firebase.firestore.Query.Direction.DESCENDING) // Order by latest history first
                .get()
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful()) {
                        historicalRosters.clear();
                        for (QueryDocumentSnapshot document : task.getResult()) {
                            historicalRosters.add(document.getData());
                        }
                        historyAdapter.notifyDataSetChanged();
                        if (historicalRosters.isEmpty()) {
                            Toast.makeText(RosterHistoryActivity.this, "لا توجد سجلات روستر محفوظة.", Toast.LENGTH_SHORT).show();
                        }
                    } else {
                        Toast.makeText(RosterHistoryActivity.this, "خطأ في جلب سجلات الروستر: " + task.getException().getMessage(), Toast.LENGTH_SHORT).show();
                    }
                });
    }

    // --- RosterHistoryAdapter and ViewHolder ---
    public static class RosterHistoryAdapter extends RecyclerView.Adapter<RosterHistoryAdapter.HistoryViewHolder> {

        private List<Map<String, Object>> historyList;
        private SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault());

        public RosterHistoryAdapter(List<Map<String, Object>> historyList) {
            this.historyList = historyList;
        }

        @NonNull
        @Override
        public HistoryViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_roster_history_card, parent, false);
            return new HistoryViewHolder(view);
        }

        @Override
        public void onBindViewHolder(@NonNull HistoryViewHolder holder, int position) {
            Map<String, Object> historicalEntry = historyList.get(position);

            // Corrected: Use com.google.firebase.firestore.Timestamp
            Timestamp timestamp = (Timestamp) historicalEntry.get("timestamp");
            if (timestamp != null) {
                holder.timestampTextView.setText("تاريخ الحفظ: " + dateFormat.format(timestamp.toDate()));
            } else {
                holder.timestampTextView.setText("تاريخ الحفظ: غير متاح");
            }

            // Dynamically add TextViews for each day's roster within this historical entry
            holder.daysContainer.removeAllViews(); // Clear previous views
            List<String> sortedDays = new ArrayList<>(Arrays.asList(
                    "السبت", "الأحد", "الإثنين", "الثلاثاء", "الأربعاء", "الخميس", "الجمعة"
            ));

            for (String day : sortedDays) {
                if (historicalEntry.containsKey(day)) {
                    Map<String, Object> dayData = (Map<String, Object>) historicalEntry.get(day);
                    if (dayData != null) {
                        List<String> nurses = (List<String>) dayData.get("nurses");
                        Long hours = (Long) dayData.get("hours");

                        TextView dayRosterTextView = new TextView(holder.itemView.getContext());
                        dayRosterTextView.setTextSize(14); // Removed 'sp' as it's not needed for programmatic text size
                        dayRosterTextView.setTextColor(holder.itemView.getContext().getResources().getColor(android.R.color.darker_gray));
                        dayRosterTextView.setPadding(0, 4, 0, 4);

                        String nursesText = nurses != null ? String.join(", ", nurses) : "لا يوجد ممرضون";
                        String hoursText = hours != null ? String.valueOf(hours) + " ساعة" : "غير محدد";

                        dayRosterTextView.setText(day + ": " + nursesText + " (" + hoursText + ")");
                        holder.daysContainer.addView(dayRosterTextView);
                    }
                }
            }
        }

        @Override
        public int getItemCount() {
            return historyList.size();
        }

        public static class HistoryViewHolder extends RecyclerView.ViewHolder {
            TextView timestampTextView;
            LinearLayout daysContainer; // To hold TextViews for each day's roster

            public HistoryViewHolder(@NonNull View itemView) {
                super(itemView);
                timestampTextView = itemView.findViewById(R.id.timestampTextView);
                daysContainer = itemView.findViewById(R.id.daysContainer);
            }
        }
    }
}