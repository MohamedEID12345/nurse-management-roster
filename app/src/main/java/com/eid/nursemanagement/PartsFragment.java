package com.eid.nursemanagement;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import com.google.firebase.firestore.QuerySnapshot;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class PartsFragment extends Fragment {

    private RecyclerView partsRecyclerView;
    private PartsAdapter partsAdapter;
    private List<Map<String, Object>> partsList;
    private FirebaseFirestore db;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_parts, container, false);

        partsRecyclerView = view.findViewById(R.id.partsRecyclerView);
        db = FirebaseFirestore.getInstance();
        partsList = new ArrayList<>();
        partsAdapter = new PartsAdapter(partsList);

        partsRecyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        partsRecyclerView.setAdapter(partsAdapter);

        return view;
    }

    @Override
    public void onResume() {
        super.onResume();
        fetchPartsData();
    }

    private void fetchPartsData() {
        db.collection("parts")
                .orderBy("timestamp", Query.Direction.DESCENDING) // لترتيب النتائج
                .get()
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful()) {
                        partsList.clear();
                        for (QueryDocumentSnapshot document : task.getResult()) {
                            partsList.add(document.getData());
                        }
                        partsAdapter.notifyDataSetChanged();
                    } else {
                        Toast.makeText(getContext(), "خطأ في جلب بيانات الجزئيات: " + task.getException().getMessage(), Toast.LENGTH_SHORT).show();
                    }
                });
    }

    // --- PartsAdapter and ViewHolder ---
    public static class PartsAdapter extends RecyclerView.Adapter<PartsAdapter.PartViewHolder> {

        private List<Map<String, Object>> partsDataList;

        public PartsAdapter(List<Map<String, Object>> partsDataList) {
            this.partsDataList = partsDataList;
        }

        @NonNull
        @Override
        public PartViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            // تأكد من استخدام التصميم الصحيح
            View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_part_row, parent, false);
            return new PartViewHolder(view);
        }

        @Override
        public void onBindViewHolder(@NonNull PartViewHolder holder, int position) {
            Map<String, Object> part = partsDataList.get(position);
            String name = (String) part.get("name");
            String ownerName = (String) part.get("ownerName"); // <-- إضافة جديدة
            Long hours = (Long) part.get("hours");

            holder.partNameTextView.setText(name);

            // <-- إضافة جديدة لعرض اسم صاحب الجزئية
            if (ownerName != null) {
                holder.partOwnerTextView.setText("السبب: " + ownerName);
            } else {
                holder.partOwnerTextView.setText("صاحب الجزئية: غير محدد");
            }

            holder.partHoursTextView.setText("عدد الساعات: " + (hours != null ? String.valueOf(hours) : "غير محدد"));
        }

        @Override
        public int getItemCount() {
            return partsDataList.size();
        }

        public static class PartViewHolder extends RecyclerView.ViewHolder {
            TextView partNameTextView;
            TextView partOwnerTextView; // <-- إضافة جديدة
            TextView partHoursTextView;

            public PartViewHolder(@NonNull View itemView) {
                super(itemView);
                partNameTextView = itemView.findViewById(R.id.partNameTextView);
                partOwnerTextView = itemView.findViewById(R.id.partOwnerTextView); // <-- إضافة جديدة
                partHoursTextView = itemView.findViewById(R.id.partHoursTextView);
            }
        }
    }
}