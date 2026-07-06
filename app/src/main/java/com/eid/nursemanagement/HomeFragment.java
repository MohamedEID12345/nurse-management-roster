package com.eid.nursemanagement;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.Typeface; // For custom font in PDF (if used)
import android.graphics.drawable.LayerDrawable;
import android.graphics.pdf.PdfDocument;
import android.os.Bundle;
import android.os.Environment;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashMap; // To preserve insertion order for days/nurses
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;

// Utility class to hold cell data
class GridCellData {
    public int viewType;
    public String text;
    public String nurseName; // Relevant for nurse-related cells, to get their specific color
    public int nurseColor; // Specific color for this nurse, used for their working cells
    public boolean isCurrentDayHighlight; // True if this cell's column is the current day
    public boolean worksThisDay; // True if nurse works this specific day (for coloring)

    // Constructor for header cells ("اليوم", "التاريخ", Day Name, Day Number)
    public GridCellData(int viewType, String text) {
        this.viewType = viewType;
        this.text = text;
        this.nurseColor = Color.TRANSPARENT; // Not applicable for headers
        this.isCurrentDayHighlight = false;
        this.worksThisDay = false; // Not applicable for headers
    }

    // Constructor for Nurse Name Cell
    public GridCellData(int viewType, String nurseName, int nurseColor) {
        this.viewType = viewType;
        this.text = nurseName; // Nurse name is the text
        this.nurseName = nurseName;
        this.nurseColor = nurseColor; // Nurse's unique color
        this.isCurrentDayHighlight = false;
        this.worksThisDay = false; // Not applicable for nurse name cell itself
    }

    // Constructor for Roster Data Cell (Time or empty)
    public GridCellData(int viewType, String text, String nurseName, int nurseColor, boolean isCurrentDayHighlight, boolean worksThisDay) {
        this.viewType = viewType;
        this.text = text; // The time (e.g., "24") or empty string
        this.nurseName = nurseName;
        this.nurseColor = nurseColor; // Nurse's unique color for cell background if works
        this.isCurrentDayHighlight = isCurrentDayHighlight; // For green overlay
        this.worksThisDay = worksThisDay; // To decide if cell should be colored
    }
}


public class HomeFragment extends Fragment {

    private RecyclerView monthlyRosterGridRecyclerView;
    private MonthlyRosterGridAdapter gridAdapter;
    private FirebaseFirestore db;
    private Button exportPdfButton;
    private Calendar currentDisplayCalendar;
    private TextView displayCurrentMonthYearTextView;

    private List<GridCellData> gridItems;
    private List<String> nurseNamesSorted;
    private Map<String, Map<String, Object>> nursesScheduleMap;

    private Map<String, Integer> nurseColors;
    private Random random;

    // Define View Types as constants (updated for "اليوم" and "التاريخ" cells)
    private static final int VIEW_TYPE_TOP_LEFT_CORNER = 0;   // Cell for "اليوم"
    private static final int VIEW_TYPE_TOP_SECOND_CORNER = 1; // Cell for "التاريخ"
    private static final int VIEW_TYPE_DAY_NAME_HEADER = 2;   // Row for "السبت", "الأحد", ...
    private static final int VIEW_TYPE_DAY_NUMBER_HEADER = 3; // Row for "1", "2", "3", ...
    private static final int VIEW_TYPE_NURSE_NAME_CELL = 4;   // Nurse name column on the right
    private static final int VIEW_TYPE_ROSTER_DATA_CELL = 5;  // Main grid cells with time or empty

    // Predefined colors for nurses to ensure good contrast and variety
    private int[] predefinedNurseColors = {
            Color.parseColor("#ADD8E6"), // Light Blue
            Color.parseColor("#90EE90"), // Light Green
            Color.parseColor("#FFDAB9"), // Peach Puff
            Color.parseColor("#FFFFE0"), // Light Yellow
            Color.parseColor("#DDA0DD"), // Plum
            Color.parseColor("#FFB6C1"), // Light Pink
            Color.parseColor("#E0FFFF"), // Light Cyan
            Color.parseColor("#F0E68C"), // Khaki
            Color.parseColor("#B0C4DE"), // Light Steel Blue
            Color.parseColor("#FAFAD2")  // Lemon Chiffon
            // Add more as needed if you have many nurses
    };
    private int colorIndex = 0; // To pick colors sequentially from predefined list

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_home, container, false);

        monthlyRosterGridRecyclerView = view.findViewById(R.id.monthlyRosterGridRecyclerView);
        exportPdfButton = view.findViewById(R.id.exportPdfButton);
        displayCurrentMonthYearTextView = view.findViewById(R.id.displayCurrentMonthYearTextView);
        ImageButton displayPrevMonthButton = view.findViewById(R.id.displayPrevMonthButton);
        ImageButton displayNextMonthButton = view.findViewById(R.id.displayNextMonthButton);

        db = FirebaseFirestore.getInstance();
        currentDisplayCalendar = Calendar.getInstance();
        gridItems = new ArrayList<>();
        nurseNamesSorted = new ArrayList<>();
        nursesScheduleMap = new LinkedHashMap<>();
        nurseColors = new HashMap<>();
        random = new Random();
        final int NURSE_NAME_COLUMN_SPAN = 3;

        Calendar tempCalendarForDays = (Calendar) currentDisplayCalendar.clone();
        tempCalendarForDays.set(Calendar.DAY_OF_MONTH, 1);
        int numDaysInMonth = tempCalendarForDays.getActualMaximum(Calendar.DAY_OF_MONTH);
        int totalSpanCount = NURSE_NAME_COLUMN_SPAN + numDaysInMonth;

        GridLayoutManager gridLayoutManager = new GridLayoutManager(getContext(), totalSpanCount);
        gridLayoutManager.setSpanSizeLookup(new GridLayoutManager.SpanSizeLookup() {
            @Override
            public int getSpanSize(int position) {
                int viewType = gridItems.get(position).viewType;

                switch (viewType) {
                    case VIEW_TYPE_TOP_LEFT_CORNER:
                    case VIEW_TYPE_TOP_SECOND_CORNER:
                    case VIEW_TYPE_NURSE_NAME_CELL:
                        return NURSE_NAME_COLUMN_SPAN;

                    default:
                        return 1;
                }
            }
        });
        monthlyRosterGridRecyclerView.setLayoutManager(gridLayoutManager);

        gridAdapter = new MonthlyRosterGridAdapter(gridItems, getContext(), totalSpanCount);
        monthlyRosterGridRecyclerView.setAdapter(gridAdapter);

        updateMonthYearDisplay();

        displayPrevMonthButton.setOnClickListener(v -> {
            currentDisplayCalendar.add(Calendar.MONTH, -1);
            updateMonthYearDisplay();
            fetchMonthlyRosterAndBuildGrid();
        });

        displayNextMonthButton.setOnClickListener(v -> {
            currentDisplayCalendar.add(Calendar.MONTH, 1);
            updateMonthYearDisplay();
            fetchMonthlyRosterAndBuildGrid();
        });

        exportPdfButton.setOnClickListener(v -> generatePdf());

        return view;
    }

    @Override
    public void onResume() {
        super.onResume();
        fetchMonthlyRosterAndBuildGrid();
    }

    private void updateMonthYearDisplay() {
        SimpleDateFormat sdf = new SimpleDateFormat("MMMM yyyy", new Locale("ar"));
        displayCurrentMonthYearTextView.setText(sdf.format(currentDisplayCalendar.getTime()));
    }

    private String getMonthDocumentId() {
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM", Locale.US);
        return sdf.format(currentDisplayCalendar.getTime());
    }

    private int getNurseColor(String nurseName) {
        if (!nurseColors.containsKey(nurseName)) {
            if (colorIndex < predefinedNurseColors.length) {
                nurseColors.put(nurseName, predefinedNurseColors[colorIndex]);
                colorIndex++;
            } else {
                int red = random.nextInt(200) + 55;
                int green = random.nextInt(200) + 55;
                int blue = random.nextInt(200) + 55;
                nurseColors.put(nurseName, Color.rgb(red, green, blue));
            }
        }
        return nurseColors.get(nurseName);
    }

    private void fetchMonthlyRosterAndBuildGrid() {
        String docId = getMonthDocumentId();
        db.collection("roster").document(docId).get()
                .addOnSuccessListener(documentSnapshot -> {
                    if (documentSnapshot.exists()) {
                        Map<String, Object> data = documentSnapshot.getData();
                        nursesScheduleMap.clear();
                        nurseNamesSorted.clear();
                        nurseColors.clear();
                        colorIndex = 0;

                        Map<String, Object> fetchedNursesSchedule = (Map<String, Object>) data.get("nurses_schedule");
                        if (fetchedNursesSchedule != null) {
                            for (Map.Entry<String, Object> entry : fetchedNursesSchedule.entrySet()) {
                                nursesScheduleMap.put(entry.getKey(), (Map<String, Object>) entry.getValue());
                                nurseNamesSorted.add(entry.getKey());
                                getNurseColor(entry.getKey());
                            }
                            Collections.sort(nurseNamesSorted);
                        }
                    } else {
                        nursesScheduleMap.clear();
                        nurseNamesSorted.clear();
                        nurseColors.clear();
                        colorIndex = 0;
                        Toast.makeText(getContext(), "لا يوجد روستر لهذا الشهر.", Toast.LENGTH_SHORT).show();
                    }
                    buildRosterGrid();
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(getContext(), "خطأ في جلب الروستر الشهري: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                    nursesScheduleMap.clear();
                    nurseNamesSorted.clear();
                    nurseColors.clear();
                    colorIndex = 0;
                    buildRosterGrid();
                });
    }

    private void buildRosterGrid() {
        gridItems.clear();

        Calendar tempCalendar = (Calendar) currentDisplayCalendar.clone();
        tempCalendar.set(Calendar.DAY_OF_MONTH, 1);

        int daysInMonth = tempCalendar.getActualMaximum(Calendar.DAY_OF_MONTH);
        String[] arabicDaysOfWeek = getResources().getStringArray(R.array.days_of_week);

        Calendar today = Calendar.getInstance();
        int currentActualDayOfMonth = -1;
        if (today.get(Calendar.MONTH) == currentDisplayCalendar.get(Calendar.MONTH) &&
                today.get(Calendar.YEAR) == currentDisplayCalendar.get(Calendar.YEAR)) {
            currentActualDayOfMonth = today.get(Calendar.DAY_OF_MONTH);
        }

        gridItems.add(new GridCellData(VIEW_TYPE_TOP_LEFT_CORNER, "اليوم"));
        for (int i = 0; i < daysInMonth; i++) {
            tempCalendar.set(Calendar.DAY_OF_MONTH, i + 1);
            int dayOfWeek = tempCalendar.get(Calendar.DAY_OF_WEEK);
            String dayName = "";
            switch (dayOfWeek) {
                case Calendar.SATURDAY: dayName = arabicDaysOfWeek[0]; break;
                case Calendar.SUNDAY: dayName = arabicDaysOfWeek[1]; break;
                case Calendar.MONDAY: dayName = arabicDaysOfWeek[2]; break;
                case Calendar.TUESDAY: dayName = arabicDaysOfWeek[3]; break;
                case Calendar.WEDNESDAY: dayName = arabicDaysOfWeek[4]; break;
                case Calendar.THURSDAY: dayName = arabicDaysOfWeek[5]; break;
                case Calendar.FRIDAY: dayName = arabicDaysOfWeek[6]; break;
            }
            gridItems.add(new GridCellData(VIEW_TYPE_DAY_NAME_HEADER, dayName));
        }
        gridItems.add(new GridCellData(VIEW_TYPE_TOP_SECOND_CORNER, "التاريخ"));
        for (int i = 1; i <= daysInMonth; i++) {
            gridItems.add(new GridCellData(VIEW_TYPE_DAY_NUMBER_HEADER, String.valueOf(i)));
        }

        for (String nurseName : nurseNamesSorted) {
            int nurseColor = getNurseColor(nurseName);
            gridItems.add(new GridCellData(VIEW_TYPE_NURSE_NAME_CELL, nurseName, nurseColor));

            Map<String, Object> nurseSchedule = nursesScheduleMap.get(nurseName);

            List<Long> monthlyDays = new ArrayList<>();
            if (nurseSchedule != null && nurseSchedule.get("monthly_days") instanceof List) {
                for (Object day : (List<?>) nurseSchedule.get("monthly_days")) {
                    if (day instanceof Number) {
                        monthlyDays.add(((Number) day).longValue());
                    }
                }
            }

            Long individualHoursPerShift = 0L;
            if (nurseSchedule != null && nurseSchedule.get("hours_per_shift") instanceof Number) {
                individualHoursPerShift = ((Number) nurseSchedule.get("hours_per_shift")).longValue();
            }

            for (int i = 1; i <= daysInMonth; i++) {
                boolean worksToday = monthlyDays.contains((long) i);
                String cellContent = worksToday ? String.valueOf(individualHoursPerShift) : "";
                boolean isCurrentDayColumn = (i == currentActualDayOfMonth);

                gridItems.add(new GridCellData(VIEW_TYPE_ROSTER_DATA_CELL, cellContent, nurseName, nurseColor, isCurrentDayColumn, worksToday));
            }
        }

        final int NURSE_NAME_COLUMN_SPAN = 3;
        int totalSpanCount = NURSE_NAME_COLUMN_SPAN + daysInMonth;
        if (gridAdapter != null) {
            gridAdapter.updateNumColumns(totalSpanCount);
            gridAdapter.updateCurrentDisplayCalendar(currentDisplayCalendar);
            gridAdapter.notifyDataSetChanged();
        }
    }


    public class MonthlyRosterGridAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {

        private List<GridCellData> items;
        private Context context;
        private int numColumns;
        private Calendar currentDisplayCalendar;

        public MonthlyRosterGridAdapter(List<GridCellData> items, Context context, int numColumns) {
            this.items = items;
            this.context = context;
            this.numColumns = numColumns;
        }

        public void updateNumColumns(int newNumColumns) {
            this.numColumns = newNumColumns;
        }

        public void updateCurrentDisplayCalendar(Calendar calendar) {
            this.currentDisplayCalendar = calendar;
        }

        @Override
        public int getItemViewType(int position) {
            return items.get(position).viewType;
        }

        @NonNull
        @Override
        public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            LayoutInflater inflater = LayoutInflater.from(parent.getContext());
            View view;
            switch (viewType) {
                case VIEW_TYPE_TOP_LEFT_CORNER:
                    view = inflater.inflate(R.layout.item_grid_top_left_corner_cell, parent, false);
                    return new TopLeftCornerCellViewHolder(view);
                case VIEW_TYPE_TOP_SECOND_CORNER:
                    view = inflater.inflate(R.layout.item_grid_top_second_corner_cell, parent, false);
                    return new TopSecondCornerCellViewHolder(view);
                case VIEW_TYPE_DAY_NAME_HEADER:
                    view = inflater.inflate(R.layout.item_grid_day_name_header, parent, false);
                    return new DayNameHeaderViewHolder(view);
                case VIEW_TYPE_DAY_NUMBER_HEADER:
                    view = inflater.inflate(R.layout.item_grid_day_number_header, parent, false);
                    return new DayNumberHeaderViewHolder(view);
                case VIEW_TYPE_NURSE_NAME_CELL:
                    view = inflater.inflate(R.layout.item_grid_nurse_name_cell, parent, false);
                    return new NurseNameCellViewHolder(view);
                case VIEW_TYPE_ROSTER_DATA_CELL:
                    view = inflater.inflate(R.layout.item_grid_roster_data_cell, parent, false);
                    return new RosterDataCellViewHolder(view);
                default:
                    throw new IllegalArgumentException("Invalid view type: " + viewType);
            }
        }

        @Override
        public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
            GridCellData cellData = items.get(position);

            Calendar today = Calendar.getInstance();
            boolean isActualCurrentMonth = (currentDisplayCalendar != null &&
                    today.get(Calendar.MONTH) == currentDisplayCalendar.get(Calendar.MONTH) &&
                    today.get(Calendar.YEAR) == currentDisplayCalendar.get(Calendar.YEAR));
            int currentActualDayOfMonth = isActualCurrentMonth ? today.get(Calendar.DAY_OF_MONTH) : -1;

            holder.itemView.setBackgroundResource(R.drawable.cell_border);

            LayerDrawable layerDrawable = (LayerDrawable) holder.itemView.getBackground().mutate();

            android.graphics.drawable.GradientDrawable backgroundLayer =
                    (android.graphics.drawable.GradientDrawable) layerDrawable.findDrawableByLayerId(R.id.cell_background_layer);

            switch (cellData.viewType) {
                case VIEW_TYPE_TOP_LEFT_CORNER:
                    TopLeftCornerCellViewHolder topLeftHolder = (TopLeftCornerCellViewHolder) holder;
                    topLeftHolder.textView.setText(cellData.text);
                    backgroundLayer.setColor(Color.parseColor("#EFEFEF")); // Light gray
                    break;

                case VIEW_TYPE_TOP_SECOND_CORNER:
                    TopSecondCornerCellViewHolder topSecondHolder = (TopSecondCornerCellViewHolder) holder;
                    topSecondHolder.textView.setText(cellData.text);
                    backgroundLayer.setColor(Color.parseColor("#EFEFEF")); // Light gray
                    break;

                case VIEW_TYPE_DAY_NAME_HEADER:
                    DayNameHeaderViewHolder dayNameHolder = (DayNameHeaderViewHolder) holder;
                    dayNameHolder.dayNameTextView.setText(cellData.text);
                    backgroundLayer.setColor(Color.parseColor("#EFEFEF")); // Light gray
                    break;

                case VIEW_TYPE_DAY_NUMBER_HEADER:
                    DayNumberHeaderViewHolder dayNumHolder = (DayNumberHeaderViewHolder) holder;
                    dayNumHolder.dayNumberTextView.setText(cellData.text);
                    try {
                        int dayNumber = Integer.parseInt(cellData.text);
                        if (dayNumber == currentActualDayOfMonth && isActualCurrentMonth) {
                            backgroundLayer.setColor(Color.parseColor("#C8E6C9"));
                        } else {
                            backgroundLayer.setColor(Color.parseColor("#EFEFEF"));
                        }
                    } catch (NumberFormatException e) {
                        backgroundLayer.setColor(Color.parseColor("#EFEFEF"));
                    }
                    break;

                case VIEW_TYPE_NURSE_NAME_CELL:
                    NurseNameCellViewHolder nurseNameHolder = (NurseNameCellViewHolder) holder;
                    nurseNameHolder.nurseNameTextView.setText(cellData.text);
                    backgroundLayer.setColor(cellData.nurseColor);
                    break;

                case VIEW_TYPE_ROSTER_DATA_CELL:
                    RosterDataCellViewHolder dataHolder = (RosterDataCellViewHolder) holder;
                    dataHolder.rosterDataTextView.setText(cellData.text);

                    int baseColor = cellData.worksThisDay ? cellData.nurseColor : Color.WHITE;

                    if (cellData.isCurrentDayHighlight && isActualCurrentMonth) {
                        baseColor = blendColors(baseColor, Color.parseColor("#E0FFE0"), 0.5f);
                    }

                    backgroundLayer.setColor(baseColor);
                    break;
            }
        }

        private int blendColors(int color1, int color2, float ratio) {
            final float inverseRatio = 1f - ratio;
            float r = (Color.red(color1) * ratio) + (Color.red(color2) * inverseRatio);
            float g = (Color.green(color1) * ratio) + (Color.green(color2) * inverseRatio);
            float b = (Color.blue(color1) * ratio) + (Color.blue(color2) * inverseRatio);
            return Color.rgb((int) r, (int) g, (int) b);
        }

        @Override
        public int getItemCount() {
            return items.size();
        }

        public class TopLeftCornerCellViewHolder extends RecyclerView.ViewHolder {
            TextView textView;
            public TopLeftCornerCellViewHolder(@NonNull View itemView) {
                super(itemView);
                textView = itemView.findViewById(R.id.textViewCorner);
            }
        }

        public class TopSecondCornerCellViewHolder extends RecyclerView.ViewHolder {
            TextView textView;
            public TopSecondCornerCellViewHolder(@NonNull View itemView) {
                super(itemView);
                textView = itemView.findViewById(R.id.textViewCorner);
            }
        }

        public class DayNameHeaderViewHolder extends RecyclerView.ViewHolder {
            TextView dayNameTextView;
            public DayNameHeaderViewHolder(@NonNull View itemView) {
                super(itemView);
                dayNameTextView = itemView.findViewById(R.id.dayNameHeaderTextView);
            }
        }

        public class DayNumberHeaderViewHolder extends RecyclerView.ViewHolder {
            TextView dayNumberTextView;
            public DayNumberHeaderViewHolder(@NonNull View itemView) {
                super(itemView);
                dayNumberTextView = itemView.findViewById(R.id.dayNumberHeaderTextView);
            }
        }

        public class NurseNameCellViewHolder extends RecyclerView.ViewHolder {
            TextView nurseNameTextView;
            public NurseNameCellViewHolder(@NonNull View itemView) {
                super(itemView);
                nurseNameTextView = itemView.findViewById(R.id.nurseNameCellTextView);
            }
        }

        public class RosterDataCellViewHolder extends RecyclerView.ViewHolder {
            TextView rosterDataTextView;
            public RosterDataCellViewHolder(@NonNull View itemView) {
                super(itemView);
                rosterDataTextView = itemView.findViewById(R.id.rosterDataTextView);
            }
        }
    }

    private void generatePdf() {
        if (nursesScheduleMap == null || nursesScheduleMap.isEmpty()) {
            Toast.makeText(getContext(), "لا توجد بيانات لتصديرها.", Toast.LENGTH_SHORT).show();
            return;
        }

        PdfDocument document = new PdfDocument();

        int pageWidth = 842;
        int pageHeight = 595;
        int margin = 20;
        int contentWidth = pageWidth - (margin * 2);

        int nurseNameColWidth = 100;
        int rowHeight = 25;
        int headerRowHeight = 30;
        int topHeaderHeight = 60;
        int footerHeight = 40;

        int daysInMonth = currentDisplayCalendar.getActualMaximum(Calendar.DAY_OF_MONTH);
        int dayColWidth = (contentWidth - nurseNameColWidth) / daysInMonth;

        Paint titlePaint = new Paint();
        titlePaint.setTextSize(18);
        titlePaint.setColor(Color.BLACK);
        titlePaint.setTextAlign(Paint.Align.CENTER);
        titlePaint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));

        Paint headerTextPaint = new Paint();
        headerTextPaint.setTextSize(9);
        headerTextPaint.setColor(Color.BLACK);
        headerTextPaint.setTextAlign(Paint.Align.CENTER);
        headerTextPaint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));

        Paint nurseNameTextPaint = new Paint();
        nurseNameTextPaint.setTextSize(10);
        nurseNameTextPaint.setColor(Color.BLACK);
        nurseNameTextPaint.setTextAlign(Paint.Align.CENTER);

        Paint cellTextPaint = new Paint();
        cellTextPaint.setTextSize(9);
        cellTextPaint.setColor(Color.BLACK);
        cellTextPaint.setTextAlign(Paint.Align.CENTER);

        Paint borderPaint = new Paint();
        borderPaint.setStyle(Paint.Style.STROKE);
        borderPaint.setStrokeWidth(0.75f);
        borderPaint.setColor(Color.DKGRAY);

        Paint fillPaint = new Paint();
        fillPaint.setStyle(Paint.Style.FILL);

        Paint footerPaint = new Paint();
        footerPaint.setTextSize(12);
        footerPaint.setColor(Color.DKGRAY);
        footerPaint.setTextAlign(Paint.Align.LEFT);

        int pageNumber = 1;
        PdfDocument.PageInfo pageInfo = new PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create();
        PdfDocument.Page currentPage = document.startPage(pageInfo);
        Canvas canvas = currentPage.getCanvas();

        drawPageHeader(canvas, pageWidth, topHeaderHeight);
        drawPageFooter(canvas, pageHeight, margin, "إشراف / م: محمد السيد", footerPaint);

        int currentY = topHeaderHeight + 20;
        String tableTitle = "جدول الروستر الشهري - " + displayCurrentMonthYearTextView.getText().toString();
        canvas.drawText(tableTitle, pageWidth / 2, currentY, titlePaint);
        currentY += 30;

        drawPdfTableHeaders(canvas, currentY, margin, nurseNameColWidth, dayColWidth, headerRowHeight, daysInMonth, borderPaint, headerTextPaint);
        currentY += (headerRowHeight * 2);

        for (String nurseName : nurseNamesSorted) {

            if (currentY + rowHeight > pageHeight - margin - footerHeight) {
                document.finishPage(currentPage);

                pageNumber++;
                pageInfo = new PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create();
                currentPage = document.startPage(pageInfo);
                canvas = currentPage.getCanvas();

                currentY = margin + topHeaderHeight;

                drawPageHeader(canvas, pageWidth, topHeaderHeight);
                drawPageFooter(canvas, pageHeight, margin, "إشراف / م: محمد السيد", footerPaint);
                drawPdfTableHeaders(canvas, currentY, margin, nurseNameColWidth, dayColWidth, headerRowHeight, daysInMonth, borderPaint, headerTextPaint);
                currentY += (headerRowHeight * 2);
            }

            int nurseColor = getNurseColor(nurseName);

            Rect nurseNameRect = new Rect(margin, currentY, margin + nurseNameColWidth, currentY + rowHeight);
            fillPaint.setColor(nurseColor);
            canvas.drawRect(nurseNameRect, fillPaint);
            canvas.drawRect(nurseNameRect, borderPaint);
            canvas.drawText(nurseName, nurseNameRect.centerX(), nurseNameRect.centerY() + (nurseNameTextPaint.getTextSize() / 2), nurseNameTextPaint);

            Map<String, Object> nurseSchedule = nursesScheduleMap.get(nurseName);
            List<Long> monthlyDays = new ArrayList<>();
            if (nurseSchedule != null && nurseSchedule.get("monthly_days") instanceof List) {
                for (Object day : (List<?>) nurseSchedule.get("monthly_days")) {
                    if (day instanceof Number) monthlyDays.add(((Number) day).longValue());
                }
            }
            Long hours = 0L;
            if (nurseSchedule != null && nurseSchedule.get("hours_per_shift") instanceof Number) {
                hours = ((Number) nurseSchedule.get("hours_per_shift")).longValue();
            }
            String cellContent = String.valueOf(hours);

            int currentX = margin + nurseNameColWidth;
            for (int i = 1; i <= daysInMonth; i++) {
                boolean worksToday = monthlyDays.contains((long) i);
                Rect cellRect = new Rect(currentX, currentY, currentX + dayColWidth, currentY + rowHeight);
                if (worksToday) {
                    fillPaint.setColor(nurseColor);
                    canvas.drawRect(cellRect, fillPaint);
                    canvas.drawText(cellContent, cellRect.centerX(), cellRect.centerY() + (cellTextPaint.getTextSize() / 2), cellTextPaint);
                }
                canvas.drawRect(cellRect, borderPaint);
                currentX += dayColWidth;
            }

            currentY += rowHeight;
        }

        document.finishPage(currentPage);

        String fileName = "Roster_" + new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(new Date()) + ".pdf";
        File downloadsDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS);
        File file = new File(downloadsDir, fileName);

        try (FileOutputStream fos = new FileOutputStream(file)) {
            document.writeTo(fos);
            Toast.makeText(getContext(), "تم حفظ الملف بنجاح في التنزيلات: " + fileName, Toast.LENGTH_LONG).show();
        } catch (IOException e) {
            Toast.makeText(getContext(), "خطأ في حفظ ملف PDF: " + e.getMessage(), Toast.LENGTH_LONG).show();
            e.printStackTrace();
        } finally {
            document.close();
        }
    }

    private void drawPageHeader(Canvas canvas, int pageWidth, int headerHeight) {
        Paint headerBgPaint = new Paint();
        headerBgPaint.setColor(Color.parseColor("#0D47A1")); // Dark Blue
        headerBgPaint.setStyle(Paint.Style.FILL);
        canvas.drawRect(0, 0, pageWidth, headerHeight, headerBgPaint);

        try {
            Bitmap logoBitmap = BitmapFactory.decodeResource(getContext().getResources(), R.drawable.whitelogo);
            int logoHeight = 45;
            int logoWidth = (int) (logoBitmap.getWidth() * ((float) logoHeight / logoBitmap.getHeight()));
            Bitmap scaledLogo = Bitmap.createScaledBitmap(logoBitmap, logoWidth, logoHeight, true);
            float logoX = (pageWidth - scaledLogo.getWidth()) / 2.0f;
            float logoY = (headerHeight - scaledLogo.getHeight()) / 2.0f;
            canvas.drawBitmap(scaledLogo, logoX, logoY, null);
        } catch (Exception e) {
            // في حال عدم وجود اللوجو
        }
    }

    private void drawPageFooter(Canvas canvas, int pageHeight, int margin, String text, Paint paint) {
        float y = pageHeight - margin;
        canvas.drawText(text, margin, y, paint);
    }

    private void drawPdfTableHeaders(Canvas canvas, int startY, int margin, int nurseColWidth, int dayColWidth, int headerRowHeight, int daysInMonth, Paint borderPaint, Paint headerTextPaint) {
        Paint headerFillPaint = new Paint();
        headerFillPaint.setStyle(Paint.Style.FILL);
        headerFillPaint.setColor(Color.parseColor("#E0E0E0"));

        String[] arabicDaysOfWeek = getResources().getStringArray(R.array.days_of_week);
        Calendar tempCalendar = (Calendar) currentDisplayCalendar.clone();

        int currentX = margin;

        Rect todayHeaderRect = new Rect(currentX, startY, currentX + nurseColWidth, startY + headerRowHeight);
        canvas.drawRect(todayHeaderRect, headerFillPaint);
        canvas.drawRect(todayHeaderRect, borderPaint);
        canvas.drawText("اليوم", todayHeaderRect.centerX(), todayHeaderRect.centerY() + headerTextPaint.getTextSize() / 2, headerTextPaint);
        currentX += nurseColWidth;

        for (int i = 0; i < daysInMonth; i++) {
            tempCalendar.set(Calendar.DAY_OF_MONTH, i + 1);
            int dayOfWeek = tempCalendar.get(Calendar.DAY_OF_WEEK);

            // ---  بداية التعديل ---
            // هذا هو الجزء الذي تم إصلاحه.
            // نستخدم نفس منطق الـ switch الموجود في عرض الجدول على الشاشة لضمان التطابق.
            String dayName = "";
            switch (dayOfWeek) {
                case Calendar.SATURDAY: dayName = arabicDaysOfWeek[0]; break;
                case Calendar.SUNDAY: dayName = arabicDaysOfWeek[1]; break;
                case Calendar.MONDAY: dayName = arabicDaysOfWeek[2]; break;
                case Calendar.TUESDAY: dayName = arabicDaysOfWeek[3]; break;
                case Calendar.WEDNESDAY: dayName = arabicDaysOfWeek[4]; break;
                case Calendar.THURSDAY: dayName = arabicDaysOfWeek[5]; break;
                case Calendar.FRIDAY: dayName = arabicDaysOfWeek[6]; break;
            }
            // --- نهاية التعديل ---

            Rect dayNameRect = new Rect(currentX, startY, currentX + dayColWidth, startY + headerRowHeight);
            canvas.drawRect(dayNameRect, headerFillPaint);
            canvas.drawRect(dayNameRect, borderPaint);
            canvas.drawText(dayName, dayNameRect.centerX(), dayNameRect.centerY() + headerTextPaint.getTextSize() / 2, headerTextPaint);
            currentX += dayColWidth;
        }

        int secondRowY = startY + headerRowHeight;
        currentX = margin;

        Rect dateHeaderRect = new Rect(currentX, secondRowY, currentX + nurseColWidth, secondRowY + headerRowHeight);
        canvas.drawRect(dateHeaderRect, headerFillPaint);
        canvas.drawRect(dateHeaderRect, borderPaint);
        canvas.drawText("التاريخ", dateHeaderRect.centerX(), dateHeaderRect.centerY() + headerTextPaint.getTextSize() / 2, headerTextPaint);
        currentX += nurseColWidth;

        for (int i = 1; i <= daysInMonth; i++) {
            Rect dayNumRect = new Rect(currentX, secondRowY, currentX + dayColWidth, secondRowY + headerRowHeight);
            canvas.drawRect(dayNumRect, headerFillPaint);
            canvas.drawRect(dayNumRect, borderPaint);
            canvas.drawText(String.valueOf(i), dayNumRect.centerX(), dayNumRect.centerY() + headerTextPaint.getTextSize() / 2, headerTextPaint);
            currentX += dayColWidth;
        }
    }
}