package com.example.ecoenergia;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AlertDialog;
import com.example.ecoenergia.databinding.ActivityHistoryBinding;
import com.example.ecoenergia.databinding.ItemHistoryEntryBinding;
import com.example.ecoenergia.model.Consumption;
import com.example.ecoenergia.model.ConsumptionCategory;
import com.example.ecoenergia.model.ConsumptionManager;
import com.example.ecoenergia.model.EnergyCalculator;
import com.example.ecoenergia.model.HistoryCalculator;
import com.example.ecoenergia.model.CarbonCalculator;
import com.example.ecoenergia.model.FirebaseHelper;
import com.example.ecoenergia.model.FirestoreData;
import com.example.ecoenergia.util.ScreenHelper;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

public class HistoryActivity extends AppCompatActivity {
    private ActivityHistoryBinding binding;
    private final ConsumptionManager manager = ConsumptionManager.getInstance();
    private String uid;
    private boolean pronto, ocupado;
    private final Locale pt = Locale.forLanguageTag("pt-PT");

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        uid = FirebaseHelper.getInstance().getCurrentUserId();
        if (uid == null) { irParaLogin(); return; }
        binding = ActivityHistoryBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        ScreenHelper.setupEdgeToEdgeSingle(binding.headerLayout, binding.scrollView);
        binding.btnBack.setOnClickListener(v -> finish());
        binding.btnRefresh.setOnClickListener(v -> carregar());
        binding.spPeriod.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item,
                new String[]{"Hoje", "Esta semana", "Este mês", "Este ano", "Todos os registos"}));
        binding.spPeriod.setSelection(2);
        List<String> categorias = new ArrayList<>();
        categorias.add("Todas as categorias");
        categorias.addAll(Arrays.asList(ConsumptionCategory.TODAS));
        binding.spCategory.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, categorias));
        AdapterView.OnItemSelectedListener listener = new AdapterView.OnItemSelectedListener() {
            @Override public void onNothingSelected(AdapterView<?> parent) { }
            @Override public void onItemSelected(AdapterView<?> parent, View v, int pos, long id) { if (pronto) mostrar(); }
        };
        binding.spPeriod.setOnItemSelectedListener(listener);
        binding.spCategory.setOnItemSelectedListener(listener);
        binding.etSearch.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) { }
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) { if (pronto) mostrar(); }
            @Override public void afterTextChanged(Editable s) { }
        });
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
        if (ocupado || !sessaoValida()) return;
        pronto = false;
        ocupado = true;
        binding.listHistory.removeAllViews();
        binding.tvSummary.setText("—");
        binding.chartHistory.setData(new float[0], new String[0], 0);
        binding.tvStatus.setText("A carregar registos…");
        binding.btnRefresh.setEnabled(false);
        manager.carregarDados(ok -> {
            if (!ativa()) return;
            ocupado = false;
            pronto = ok;
            binding.btnRefresh.setEnabled(true);
            if (ok) mostrar();
            else binding.tvStatus.setText("Não foi possível carregar os registos. Tente atualizar.");
        });
    }

    // Os períodos referem-se ao calendário local; não inventamos horas para registos que só têm data.
    private void mostrar() {
        if (!pronto || !sessaoValida()) return;
        LocalDate hoje = LocalDate.now();
        LocalDate inicio;
        switch (binding.spPeriod.getSelectedItemPosition()) {
            case 0: inicio = hoje; break;
            case 1: inicio = hoje.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)); break;
            case 2: inicio = hoje.withDayOfMonth(1); break;
            case 3: inicio = hoje.withDayOfYear(1); break;
            default: inicio = LocalDate.MIN;
        }
        List<Consumption> lista = EnergyCalculator.filtrarPorDatas(manager.getConsumos(), inicio, hoje);
        String categoria = String.valueOf(binding.spCategory.getSelectedItem());
        String pesquisa = binding.etSearch.getText().toString().trim().toLowerCase(pt);
        if (binding.spCategory.getSelectedItemPosition() > 0) lista.removeIf(c -> !categoria.equals(c.getCategoria()));
        lista.removeIf(c -> c.getNomeEquipamento() == null || !c.getNomeEquipamento().toLowerCase(pt).contains(pesquisa));
        lista.sort((a,b) -> {
            int comparacao = EnergyCalculator.parseDate(b.getDataIso()).compareTo(EnergyCalculator.parseDate(a.getDataIso()));
            return comparacao != 0 ? comparacao : Long.compare(b.getTimestamp(), a.getTimestamp());
        });
        double total = 0;
        binding.listHistory.removeAllViews();
        DateTimeFormatter formato = DateTimeFormatter.ofPattern("dd/MM/uuuu");
        for (Consumption c : lista) {
            total += c.getKwh();
            ItemHistoryEntryBinding item = ItemHistoryEntryBinding.inflate(getLayoutInflater(), binding.listHistory, false);
            item.tvTitle.setText(c.getNomeEquipamento());
            item.tvDetails.setText(String.format(pt, "%s · %s\n%.4f kWh estimados", c.getCategoria(), EnergyCalculator.parseDate(c.getDataIso()).format(formato), c.getKwh()));
            item.btnEdit.setOnClickListener(v -> {
                if (ocupado || !sessaoValida()) return;
                Intent i = new Intent(this, AddConsumptionActivity.class);
                i.putExtra(AddConsumptionActivity.EXTRA_CONSUMO, c);
                startActivity(i);
            });
            item.btnDelete.setOnClickListener(v -> confirmarEliminacao(c));
            binding.listHistory.addView(item.getRoot());
        }
        int periodo = binding.spPeriod.getSelectedItemPosition();
        binding.chartHistory.setData(HistoryCalculator.agrupar(lista, periodo, hoje), HistoryCalculator.labels(periodo, hoje), 0);
        binding.tvSummary.setText(String.format(pt, "%.3f kWh · %.2f €\n%.3f kg CO₂ estimados", total,
                EnergyCalculator.calcularCusto(total, manager.getPrecoKwh()), CarbonCalculator.calcularEmissoes(total, manager.getFatorEmissaoCo2())));
        binding.tvStatus.setText(lista.isEmpty() ? "Não existem registos para estes filtros." : lista.size() + " registo(s) · estimativas com os fatores atuais");
    }
    private void confirmarEliminacao(Consumption c) {
        if (ocupado) return;
        new AlertDialog.Builder(this).setTitle("Eliminar consumo?")
                .setMessage("Esta ação elimina apenas o registo selecionado.")
                .setNegativeButton("Cancelar", null).setPositiveButton("Eliminar", (d,w) -> {
                    if (ocupado || !sessaoValida()) return;
                    ocupado = true;
                    FirestoreData.eliminarConsumo(uid, c.getId()).addOnCompleteListener(t -> {
                        if (!ativa()) return;
                        ocupado = false;
                        if (t.isSuccessful()) carregar();
                        else Toast.makeText(this, "Não foi possível eliminar o consumo.", Toast.LENGTH_LONG).show();
                    });
                }).show();
    }
    private void irParaLogin() {
        Intent i = new Intent(this, LoginActivity.class);
        i.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(i); finish();
    }
}
