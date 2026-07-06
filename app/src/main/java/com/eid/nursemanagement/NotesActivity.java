// NotesActivity.java
package com.eid.nursemanagement;

import android.app.AlertDialog;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class NotesActivity extends AppCompatActivity {

    private RecyclerView notesRecyclerView;
    private NotesAdapter adapter;
    private List<Note> noteList;
    private FirebaseFirestore db;
    private FloatingActionButton addNoteFab;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_notes);

        db = FirebaseFirestore.getInstance();
        noteList = new ArrayList<>();
        adapter = new NotesAdapter(noteList);

        notesRecyclerView = findViewById(R.id.notesRecyclerView);
        notesRecyclerView.setLayoutManager(new LinearLayoutManager(this));
        notesRecyclerView.setAdapter(adapter);

        addNoteFab = findViewById(R.id.addNoteFab);
        addNoteFab.setOnClickListener(v -> showAddOrEditNoteDialog(null));

        fetchNotes();
    }

    private void fetchNotes() {
        db.collection("notes")
                .orderBy("timestamp", Query.Direction.DESCENDING)
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    noteList.clear();
                    for (QueryDocumentSnapshot document : queryDocumentSnapshots) {
                        Note note = document.toObject(Note.class);
                        note.setId(document.getId());
                        noteList.add(note);
                    }
                    adapter.notifyDataSetChanged();
                })
                .addOnFailureListener(e -> Toast.makeText(this, "Error fetching notes: " + e.getMessage(), Toast.LENGTH_SHORT).show());
    }

    private void showAddOrEditNoteDialog(final Note noteToEdit) {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle(noteToEdit == null ? "إضافة ملاحظة جديدة" : "تعديل الملاحظة");

        View view = getLayoutInflater().inflate(R.layout.dialog_add_note, null);
        builder.setView(view);

        final EditText titleInput = view.findViewById(R.id.dialogNoteTitleInput);
        final EditText detailsInput = view.findViewById(R.id.dialogNoteDetailsInput);

        if (noteToEdit != null) {
            titleInput.setText(noteToEdit.getTitle());
            detailsInput.setText(noteToEdit.getDetails());
        }

        builder.setPositiveButton("حفظ", (dialog, which) -> {
            String title = titleInput.getText().toString().trim();
            String details = detailsInput.getText().toString().trim();

            if (title.isEmpty()) {
                Toast.makeText(this, "الرجاء إدخال عنوان للملاحظة", Toast.LENGTH_SHORT).show();
                return;
            }

            Map<String, Object> noteData = new HashMap<>();
            noteData.put("title", title);
            noteData.put("details", details);

            if (noteToEdit == null) { // إضافة جديدة
                noteData.put("timestamp", FieldValue.serverTimestamp());
                db.collection("notes").add(noteData)
                        .addOnSuccessListener(documentReference -> {
                            Toast.makeText(this, "تم إضافة الملاحظة", Toast.LENGTH_SHORT).show();
                            fetchNotes(); // تحديث القائمة
                        })
                        .addOnFailureListener(e -> Toast.makeText(this, "خطأ في الإضافة", Toast.LENGTH_SHORT).show());
            } else { // تعديل
                db.collection("notes").document(noteToEdit.getId()).update(noteData)
                        .addOnSuccessListener(aVoid -> {
                            Toast.makeText(this, "تم تعديل الملاحظة", Toast.LENGTH_SHORT).show();
                            fetchNotes(); // تحديث القائمة
                        })
                        .addOnFailureListener(e -> Toast.makeText(this, "خطأ في التعديل", Toast.LENGTH_SHORT).show());
            }
        });

        builder.setNegativeButton("إلغاء", null);
        builder.show();
    }

    private void showNoteOptionsDialog(final Note note) {
        new AlertDialog.Builder(this)
                .setTitle("اختر إجراء")
                .setItems(new CharSequence[]{"تعديل", "حذف"}, (dialog, which) -> {
                    if (which == 0) { // تعديل
                        showAddOrEditNoteDialog(note);
                    } else { // حذف
                        confirmDeleteNote(note);
                    }
                })
                .show();
    }

    private void confirmDeleteNote(final Note note) {
        new AlertDialog.Builder(this)
                .setTitle("تأكيد الحذف")
                .setMessage("هل أنت متأكد من حذف هذه الملاحظة؟")
                .setPositiveButton("نعم", (dialog, which) -> {
                    db.collection("notes").document(note.getId()).delete()
                            .addOnSuccessListener(aVoid -> {
                                Toast.makeText(this, "تم حذف الملاحظة", Toast.LENGTH_SHORT).show();
                                fetchNotes(); // تحديث القائمة
                            })
                            .addOnFailureListener(e -> Toast.makeText(this, "خطأ في الحذف", Toast.LENGTH_SHORT).show());
                })
                .setNegativeButton("لا", null)
                .show();
    }

    // --- Inner Adapter Class ---
    private class NotesAdapter extends RecyclerView.Adapter<NotesAdapter.NoteViewHolder> {
        private List<Note> notes;

        public NotesAdapter(List<Note> notes) {
            this.notes = notes;
        }

        @NonNull
        @Override
        public NoteViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_note, parent, false);
            return new NoteViewHolder(view);
        }

        @Override
        public void onBindViewHolder(@NonNull NoteViewHolder holder, int position) {
            Note note = notes.get(position);
            holder.titleTextView.setText(note.getTitle());
            holder.detailsTextView.setText(note.getDetails());

            if (note.getTimestamp() != null) {
                SimpleDateFormat sdf = new SimpleDateFormat("dd-MM-yyyy hh:mm a", Locale.getDefault());
                holder.dateTextView.setText(sdf.format(note.getTimestamp().toDate()));
            } else {
                holder.dateTextView.setText("No date");
            }

            holder.itemView.setOnClickListener(v -> showNoteOptionsDialog(note));
        }

        @Override
        public int getItemCount() {
            return notes.size();
        }

        class NoteViewHolder extends RecyclerView.ViewHolder {
            TextView titleTextView, detailsTextView, dateTextView;

            public NoteViewHolder(@NonNull View itemView) {
                super(itemView);
                titleTextView = itemView.findViewById(R.id.noteTitleTextView);
                detailsTextView = itemView.findViewById(R.id.noteDetailsTextView);
                dateTextView = itemView.findViewById(R.id.noteDateTextView);
            }
        }
    }
}