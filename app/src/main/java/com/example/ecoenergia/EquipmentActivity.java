package com.example.ecoenergia;

import android.content.Intent;
import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.Toast;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import com.example.ecoenergia.databinding.ActivityEquipmentBinding;
import com.example.ecoenergia.databinding.DialogEquipmentBinding;
import com.example.ecoenergia.databinding.ItemHistoryEntryBinding;
import com.example.ecoenergia.model.ConsumptionCategory;
import com.example.ecoenergia.model.Equipment;
import com.example.ecoenergia.model.EquipmentManager;
import com.example.ecoenergia.model.FirebaseHelper;
import com.example.ecoenergia.model.FirestoreData;
import com.example.ecoenergia.util.ScreenHelper;
import java.util.Locale;

public class EquipmentActivity extends AppCompatActivity {
    private ActivityEquipmentBinding binding;
    private String uid;
    private final Locale pt = Locale.forLanguageTag("pt-PT");
    private boolean ocupado;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        uid = FirebaseHelper.getInstance().getCurrentUserId();
        if (uid == null) { irParaLogin(); return; }
        binding = ActivityEquipmentBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        ScreenHelper.setupEdgeToEdgeSingle(binding.headerLayout, binding.scrollView);
        binding.btnBack.setOnClickListener(v -> finish());
        binding.btnAdd.setOnClickListener(v -> abrirFormulario(null));
    }

    @Override protected void onResume() {
        super.onResume();
        if (isFinishing()) return;
        if (!sessaoValida()) { irParaLogin(); return; }
        carregar();
    }

    private boolean sessaoValida() { return uid != null && uid.equals(FirebaseHelper.getInstance().getCurrentUserId()); }
    private boolean ativa() { return sessaoValida() && !isFinishing() && !isDestroyed(); }

    private void carregar() {
        if (ocupado) return;
        ocupado = true;
        binding.btnAdd.setEnabled(false);
        binding.tvStatus.setText("A consultar equipamentos…");
        binding.listEquipment.removeAllViews();
        EquipmentManager.carregar((lista, ok) -> {
            if (!ativa()) return;
            ocupado = false;
            binding.btnAdd.setEnabled(true);
            binding.tvStatus.setText(ok ? (lista.isEmpty() ? "Ainda não existem equipamentos." : lista.size() + " equipamento(s)") : "Não foi possível carregar. Verifique a ligação à Internet.");
            for (Equipment e : lista) {
                ItemHistoryEntryBinding item = ItemHistoryEntryBinding.inflate(getLayoutInflater(), binding.listEquipment, false);
                item.tvTitle.setText(e.getNome());
                item.tvDetails.setText(String.format(pt, "%s · %.2f W", e.getCategoria(), e.getPotenciaW()));
                item.btnEdit.setOnClickListener(v -> abrirFormulario(e));
                item.btnDelete.setOnClickListener(v -> confirmarEliminacao(e));
                binding.listEquipment.addView(item.getRoot());
            }
        });
    }

    private void abrirFormulario(Equipment anterior) {
        if (ocupado || !sessaoValida()) return;
        DialogEquipmentBinding form = DialogEquipmentBinding.inflate(getLayoutInflater());
        form.spCategory.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, ConsumptionCategory.TODAS));
        if (anterior != null) {
            form.etName.setText(anterior.getNome());
            form.etPower.setText(String.valueOf(anterior.getPotenciaW()));
            for (int i = 0; i < ConsumptionCategory.TODAS.length; i++)
                if (ConsumptionCategory.TODAS[i].equals(anterior.getCategoria())) form.spCategory.setSelection(i);
        }
        AlertDialog dialog = new AlertDialog.Builder(this).setTitle(anterior == null ? "Novo equipamento" : "Editar equipamento")
                .setView(form.getRoot()).setNegativeButton("Cancelar", null).setPositiveButton("Guardar", null).create();
        dialog.show();
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            if (ocupado || !sessaoValida()) return;
            String nome = form.etName.getText().toString().trim();
            if (nome.isEmpty() || nome.length() > 120) { form.etName.setError("Introduza um nome até 120 caracteres"); return; }
            double potencia;
            try {
                potencia = Double.parseDouble(form.etPower.getText().toString().trim().replace(',', '.'));
                if (!Double.isFinite(potencia) || potencia <= 0 || potencia > 100000000) throw new NumberFormatException();
            } catch (NumberFormatException ex) { form.etPower.setError("Introduza uma potência positiva"); return; }
            Equipment e = new Equipment(anterior == null ? null : anterior.getId(), nome, form.spCategory.getSelectedItem().toString(), potencia);
            ocupado = true;
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setEnabled(false);
            dialog.getButton(AlertDialog.BUTTON_NEGATIVE).setEnabled(false);
            dialog.setCancelable(false);
            FirestoreData.guardarEquipamento(uid, e, anterior != null).addOnCompleteListener(t -> {
                if (!ativa()) return;
                ocupado = false;
                dialog.getButton(AlertDialog.BUTTON_POSITIVE).setEnabled(true);
                dialog.getButton(AlertDialog.BUTTON_NEGATIVE).setEnabled(true);
                dialog.setCancelable(true);
                if (t.isSuccessful()) { dialog.dismiss(); carregar(); }
                else Toast.makeText(this, "Não foi possível guardar o equipamento.", Toast.LENGTH_LONG).show();
            });
        });
    }

    private void confirmarEliminacao(Equipment e) {
        if (ocupado) return;
        new AlertDialog.Builder(this).setTitle("Eliminar equipamento?")
                .setMessage("Os registos de consumo anteriores não serão eliminados.")
                .setNegativeButton("Cancelar", null).setPositiveButton("Eliminar", (d, w) -> {
                    if (!sessaoValida() || ocupado) return;
                    ocupado = true;
                    FirestoreData.eliminarEquipamento(uid, e.getId()).addOnCompleteListener(t -> {
                        if (!ativa()) return;
                        ocupado = false;
                        if (t.isSuccessful()) carregar();
                        else Toast.makeText(this, "Não foi possível eliminar.", Toast.LENGTH_LONG).show();
                    });
                }).show();
    }
    private void irParaLogin() {
        Intent i = new Intent(this, LoginActivity.class);
        i.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(i); finish();
    }
}
