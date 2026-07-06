package com.eid.nursemanagement;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.recyclerview.widget.RecyclerView;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import java.util.List;

public class PartsAdapter extends RecyclerView.Adapter<PartsAdapter.PartViewHolder> {

    private List<DocumentSnapshot> partsList;
    private Context context;

    public PartsAdapter(List<DocumentSnapshot> partsList, Context context) {
        this.partsList = partsList;
        this.context = context;
    }

    @NonNull
    @Override
    public PartViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        // تأكد من استخدام التصميم الصحيح
        View view = LayoutInflater.from(context).inflate(R.layout.item_part, parent, false);
        return new PartViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull PartViewHolder holder, int position) {
        DocumentSnapshot snapshot = partsList.get(position);
        String name = snapshot.getString("name");
        String ownerName = snapshot.getString("ownerName"); // <-- إضافة جديدة
        Long hours = snapshot.getLong("hours");

        holder.partNameTextView.setText(name);

        // <-- إضافة جديدة لعرض اسم صاحب الجزئية
        if (ownerName != null && !ownerName.isEmpty()) {
            holder.partOwnerTextView.setText("السبب: " + ownerName);
            holder.partOwnerTextView.setVisibility(View.VISIBLE);
        } else {
            holder.partOwnerTextView.setVisibility(View.GONE);
        }

        if (hours != null) {
            holder.partHoursTextView.setText(hours + " ساعات");
        }

        holder.itemView.setOnClickListener(v -> showDeleteConfirmationDialog(snapshot.getId(), position));
    }

    private void showDeleteConfirmationDialog(String documentId, int position) {
        new AlertDialog.Builder(context)
                .setTitle("تأكيد الحذف")
                .setMessage("هل أنت متأكد من أنك تريد حذف هذه الجزئية؟")
                .setPositiveButton("حذف", (dialog, which) -> deletePart(documentId, position))
                .setNegativeButton("إلغاء", null)
                .setIcon(android.R.drawable.ic_dialog_alert)
                .show();
    }

    private void deletePart(String documentId, int position) {
        FirebaseFirestore.getInstance().collection("parts").document(documentId)
                .delete()
                .addOnSuccessListener(aVoid -> {
                    partsList.remove(position);
                    notifyItemRemoved(position);
                    notifyItemRangeChanged(position, partsList.size());
                    Toast.makeText(context, "تم الحذف بنجاح", Toast.LENGTH_SHORT).show();
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(context, "فشل الحذف: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
    }

    @Override
    public int getItemCount() {
        return partsList.size();
    }

    static class PartViewHolder extends RecyclerView.ViewHolder {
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