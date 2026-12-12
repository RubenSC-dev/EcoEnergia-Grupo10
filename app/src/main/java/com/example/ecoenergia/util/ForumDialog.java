package com.example.ecoenergia.util;

import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.Toast;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import com.example.ecoenergia.databinding.DialogPostBinding;
import com.example.ecoenergia.model.ForumRepository;
import com.google.android.gms.tasks.Task;

public final class ForumDialog {
    public interface OnSave { Task<Void> save(String titulo, String texto, String categoria); }
    private ForumDialog() { }
    public static void mostrar(AppCompatActivity activity, String titulo, String texto, String categoria,
                               OnSave guardar, Runnable atualizar) {
        DialogPostBinding b = DialogPostBinding.inflate(activity.getLayoutInflater());
        b.spCategory.setAdapter(new ArrayAdapter<>(activity, android.R.layout.simple_spinner_dropdown_item,
                ForumRepository.CATEGORIES));
        b.etTitle.setText(titulo);
        b.etBody.setText(texto);
        for (int i = 0; i < ForumRepository.CATEGORIES.length; i++) {
            if (ForumRepository.CATEGORIES[i].equals(categoria)) b.spCategory.setSelection(i);
        }
        AlertDialog dialog = new AlertDialog.Builder(activity)
                .setTitle(titulo.isEmpty() ? "Nova publicação" : "Editar publicação")
                .setView(b.getRoot())
                .setNegativeButton("Cancelar", null)
                .setPositiveButton("Guardar", null)
                .create();
        dialog.show();
        Button btnGuardar = dialog.getButton(AlertDialog.BUTTON_POSITIVE);
        btnGuardar.setOnClickListener(v -> {
            String t = b.etTitle.getText().toString().trim();
            String corpo = b.etBody.getText().toString().trim();
            if (t.isEmpty() || t.length() > 100) {
                b.etTitle.setError("Introduza um título até 100 caracteres");
                return;
            }
            if (corpo.isEmpty() || corpo.length() > 2000) {
                b.etBody.setError("Introduza um texto até 2000 caracteres");
                return;
            }
            permitirEdicao(dialog, b, false);
            guardar.save(t, corpo, String.valueOf(b.spCategory.getSelectedItem())).addOnCompleteListener(tarefa -> {
                if (activity.isFinishing() || activity.isDestroyed()) return;
                if (tarefa.isSuccessful()) {
                    dialog.dismiss();
                    atualizar.run();
                    return;
                }
                permitirEdicao(dialog, b, true);
                Toast.makeText(activity, "Não foi possível guardar a publicação. Tente novamente.",
                        Toast.LENGTH_LONG).show();
            });
        });
    }

    private static void permitirEdicao(AlertDialog dialog, DialogPostBinding binding, boolean permitir) {
        dialog.setCancelable(permitir);
        dialog.setCanceledOnTouchOutside(permitir);
        Button guardar = dialog.getButton(AlertDialog.BUTTON_POSITIVE);
        guardar.setEnabled(permitir);
        guardar.setText(permitir ? "Guardar" : "A guardar…");
        dialog.getButton(AlertDialog.BUTTON_NEGATIVE).setEnabled(permitir);
        binding.etTitle.setEnabled(permitir);
        binding.etBody.setEnabled(permitir);
        binding.spCategory.setEnabled(permitir);
    }
}
