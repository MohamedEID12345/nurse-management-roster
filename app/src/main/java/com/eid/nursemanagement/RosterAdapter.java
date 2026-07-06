package com.eid.nursemanagement;

import android.content.Context;
import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class RosterAdapter extends RecyclerView.Adapter<RosterAdapter.RosterViewHolder> {

    private List<Map<String, Object>> rosterList;
    private Context context;
    private String currentDayToHighlight = ""; // To store the day name to highlight

    public RosterAdapter(List<Map<String, Object>> rosterList, Context context) {
        this.rosterList = rosterList;
        this.context = context;
        updateCurrentDayHighlight(); // Initialize the current day
    }

    public void updateCurrentDayHighlight() {
        Calendar calendar = Calendar.getInstance();
        SimpleDateFormat sdf = new SimpleDateFormat("EEEE", new Locale("ar")); // Get day name in Arabic
        currentDayToHighlight = sdf.format(calendar.getTime());
        notifyDataSetChanged(); // Notify adapter to re-draw and apply highlight
    }

    @NonNull
    @Override
    public RosterViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_roster_row, parent, false);
        return new RosterViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull RosterViewHolder holder, int position) {
        Map<String, Object> rosterEntry = rosterList.get(position);

        String day = (String) rosterEntry.get("day"); // Assuming "day" is a field in your Firestore document
        List<String> nurses = (List<String>) rosterEntry.get("nurses"); // Assuming "nurses" is a list of strings
        Long hours = (Long) rosterEntry.get("hours"); // Assuming "hours" is a number

        holder.dayTextView.setText(day);
        holder.nursesTextView.setText(nurses != null ? String.join(", ", nurses) : "لا يوجد ممرضين");
        holder.hoursTextView.setText(hours != null ? String.valueOf(hours) + " ساعة" : "غير محدد");

        // Highlight current day
        if (day != null && day.equalsIgnoreCase(currentDayToHighlight)) {
            holder.itemView.setBackgroundColor(Color.parseColor("#E0FFE0")); // Light green
        } else {
            holder.itemView.setBackgroundColor(Color.TRANSPARENT); // No highlight
        }
    }

    @Override
    public int getItemCount() {
        return rosterList.size();
    }

    public static class RosterViewHolder extends RecyclerView.ViewHolder {
        TextView dayTextView;
        TextView nursesTextView;
        TextView hoursTextView;

        public RosterViewHolder(@NonNull View itemView) {
            super(itemView);
            dayTextView = itemView.findViewById(R.id.dayTextView);
            nursesTextView = itemView.findViewById(R.id.nursesTextView);
            hoursTextView = itemView.findViewById(R.id.hoursTextView);
        }
    }
}