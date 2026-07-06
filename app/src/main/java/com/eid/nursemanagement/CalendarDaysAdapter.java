package com.eid.nursemanagement;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class CalendarDaysAdapter extends BaseAdapter {

    private Context context;
    private Calendar month;
    private ArrayList<String> dayItems;
    // *** FIX: Use Long to match Firestore data type ***
    private Set<Long> selectedDays;

    // *** FIX: Constructor now accepts List<Long> ***
    public CalendarDaysAdapter(Context context, Calendar month, List<Long> preSelectedDays) {
        this.context = context;
        this.month = (Calendar) month.clone();
        this.selectedDays = new HashSet<>();
        if (preSelectedDays != null) {
            this.selectedDays.addAll(preSelectedDays);
        }
        populateDays();
    }

    private void populateDays() {
        dayItems = new ArrayList<>();
        Calendar calendar = (Calendar) month.clone();
        calendar.set(Calendar.DAY_OF_MONTH, 1);

        // This logic correctly calculates the offset for a week starting on Saturday
        int firstDayOfWeek = calendar.get(Calendar.DAY_OF_WEEK);
        int offset = (firstDayOfWeek - Calendar.SATURDAY + 7) % 7;

        int daysInMonth = calendar.getActualMaximum(Calendar.DAY_OF_MONTH);

        for (int i = 0; i < offset; i++) {
            dayItems.add("");
        }
        for (int i = 1; i <= daysInMonth; i++) {
            dayItems.add(String.valueOf(i));
        }
    }

    @Override
    public int getCount() {
        return dayItems.size();
    }

    @Override
    public Object getItem(int position) {
        return dayItems.get(position);
    }

    @Override
    public long getItemId(int position) {
        return position;
    }

    // في ملف CalendarDaysAdapter.java

    @Override
    public View getView(int position, View convertView, ViewGroup parent) {
        TextView dayTextView;
        if (convertView == null) {
            convertView = LayoutInflater.from(context).inflate(R.layout.item_calendar_day, parent, false);
        }
        // لا نزال نستخدم نفس الـ layout، لكننا سنتحكم في الألوان برمجيًا.
        dayTextView = (TextView) convertView;

        String day = dayItems.get(position);

        if (day.isEmpty()) {
            dayTextView.setText("");
            dayTextView.setClickable(false);
            // اجعل الخلايا الفارغة شفافة
            dayTextView.setBackgroundResource(android.R.color.transparent);

        } else {
            dayTextView.setText(day);
            long dayNumber = Long.parseLong(day);

            // *** الحل هنا: التحكم المباشر بالألوان ***
            if (selectedDays.contains(dayNumber)) {
                // الحالة المحددة: خلفية زرقاء ونص أبيض
                // أولاً، قم بتعيين الخلفية بالشكل البيضاوي
                dayTextView.setBackgroundResource(R.drawable.day_shape_selected);
                // ثانياً، قم بتغيير لون النص
                dayTextView.setTextColor(context.getResources().getColor(android.R.color.white));
            } else {
                // الحالة غير المحددة: خلفية شفافة ونص أسود
                dayTextView.setBackgroundResource(R.drawable.day_shape_default);
                dayTextView.setTextColor(context.getResources().getColor(android.R.color.black));
            }
        }
        return convertView;
    }

    public void toggleSelection(int position) {
        String day = dayItems.get(position);
        if (!day.isEmpty()) {
            // *** FIX: Parse to long ***
            long dayNumber = Long.parseLong(day);
            if (selectedDays.contains(dayNumber)) {
                selectedDays.remove(dayNumber);
            } else {
                selectedDays.add(dayNumber);
            }
            notifyDataSetChanged(); // This will redraw the grid
        }
    }

    // *** FIX: Return List<Long> ***
    public List<Long> getSelectedDaysAsList() {
        List<Long> sortedList = new ArrayList<>(selectedDays);
        Collections.sort(sortedList);
        return sortedList;
    }
}