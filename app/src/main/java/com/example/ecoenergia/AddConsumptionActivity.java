package com.example.ecoenergia;

import android.app.DatePickerDialog;
import android.content.Intent;
import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.Toast;
import android.widget.AdapterView;
import android.view.View;
import android.text.TextWatcher;
import android.text.Editable;
import com.example.ecoenergia.model.Equipment;
import com.example.ecoenergia.model.EquipmentManager;
import com.example.ecoenergia.model.FirestoreData;
import java.util.ArrayList;
import java.util.List;

import androidx.appcompat.app.AppCompatActivity;

import com.example.ecoenergia.databinding.ActivityAddConsumptionBinding;
import com.example.ecoenergia.model.FirebaseHelper;
import com.example.ecoenergia.model.ConsumptionCategory;
import com.example.ecoenergia.model.Consumption;
import com.example.ecoenergia.model.EnergyCalculator;
import com.example.ecoenergia.model.ConsumptionManager;
import com.example.ecoenergia.util.ScreenHelper;
import com.google.firebase.auth.FirebaseUser;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Calendar;
import java.util.Locale;

public class AddConsumptionActivity extends AppCompatActivity {

    public static final String EXTRA_CONSUMO = "EXTRA_CONSUMO";

    private ActivityAddConsumptionBinding binding;
    private FirebaseHelper firebaseHelper;
    private ConsumptionManager consumptionManager;
    private Consumption consumoEditar;

    private int ano, mes, dia;
    private final List<Equipment> equipamentos = new ArrayList<>();
    private String equipamentoId;
    private boolean loadingSpinner;
    private String idNovo;
    private boolean guardarEmCurso;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        firebaseHelper = FirebaseHelper.getInstance();
        if (!firebaseHelper.isLoggedIn()) {
            irParaLogin();
            return;
        }

        binding = ActivityAddConsumptionBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        consumptionManager = ConsumptionManager.getInstance();
        FirebaseUser currentUser = firebaseHelper.getCurrentFirebaseUser();
        if (currentUser != null) {
            consumptionManager.resetForUser(currentUser.getUid());
        }

        // Evita a sobreposição com as barras do Android.
        ScreenHelper.setupEdgeToEdgeSingle(binding.headerLayout, binding.scrollView);

        configurarSpinner();
        configurarDatePicker();
        carregarDadosEdicao();
        if (savedInstanceState != null) {
            ano = savedInstanceState.getInt("ano", ano);
            mes = savedInstanceState.getInt("mes", mes);
            dia = savedInstanceState.getInt("dia", dia);
            atualizarCampoData();
        }
        configurarBotoes();
        configurarEstimativa();
        idNovo = savedInstanceState == null ? java.util.UUID.randomUUID().toString()
                : savedInstanceState.getString("idNovo", java.util.UUID.randomUUID().toString());
        if (savedInstanceState != null) equipamentoId = savedInstanceState.getString("equipamentoId", equipamentoId);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (isFinishing()) return;
        if (!firebaseHelper.isLoggedIn()) { irParaLogin(); return; }
        carregarEquipamentos();
    }

    private void carregarEquipamentos() {
        binding.tvEquipmentStatus.setText("A carregar equipamentos…");
        EquipmentManager.carregar((lista, ok) -> {
            if (isFinishing() || isDestroyed()) return;
            loadingSpinner = true;
            equipamentos.clear();
            equipamentos.addAll(lista);
            List<String> nomes = new ArrayList<>();
            nomes.add("Introduzir equipamento manualmente");
            for (Equipment e : equipamentos) nomes.add(e.getNome() + " — " + e.getPotenciaW() + " W");
            binding.spEquipment.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, nomes));
            int selected = 0;
            for (int i = 0; i < equipamentos.size(); i++) if (equipamentos.get(i).getId().equals(equipamentoId)) selected = i + 1;
            binding.spEquipment.setSelection(selected);
            // O primeiro evento do Spinner não deve substituir dados de uma edição.
            final int inicial = selected;
            binding.spEquipment.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
                private int anterior = inicial;
                @Override public void onNothingSelected(AdapterView<?> parent) { }
                @Override public void onItemSelected(AdapterView<?> parent, View view, int pos, long id) {
                    if (loadingSpinner || pos == anterior) return;
                    anterior = pos;
                    if (pos == 0) { equipamentoId = null; return; }
                    Equipment e = equipamentos.get(pos - 1);
                    equipamentoId = e.getId();
                    binding.etNomeEquipamento.setText(e.getNome());
                    for (int i = 0; i < ConsumptionCategory.TODAS.length; i++)
                        if (ConsumptionCategory.TODAS[i].equals(e.getCategoria())) binding.spCategoria.setSelection(i);
                    binding.etPower.setText(String.valueOf(e.getPotenciaW()));
                    binding.checkEstimate.setChecked(true);
                    atualizarEstimativa();
                }
            });
            loadingSpinner = false;
            binding.tvEquipmentStatus.setText(ok ? (lista.isEmpty() ? "Ainda não tem equipamentos guardados." : "") : "Não foi possível carregar os equipamentos. Pode usar o modo manual.");
        });
    }

    private void configurarEstimativa() {
        binding.btnManageEquipment.setOnClickListener(v -> startActivity(new Intent(this, EquipmentActivity.class)));
        binding.checkEstimate.setOnCheckedChangeListener((v, checked) -> {
            binding.layoutEstimate.setVisibility(checked ? View.VISIBLE : View.GONE);
            binding.etKwh.setEnabled(!checked);
            if (checked) atualizarEstimativa();
        });
        TextWatcher watcher = new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) { }
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) { atualizarEstimativa(); }
            @Override public void afterTextChanged(Editable s) { }
        };
        binding.etPower.addTextChangedListener(watcher);
        binding.etDuration.addTextChangedListener(watcher);
        if (consumoEditar != null) {
            equipamentoId = consumoEditar.getEquipamentoId();
            if (consumoEditar.getPotenciaW() != null && consumoEditar.getMinutosUtilizacao() != null) {
                binding.etPower.setText(String.valueOf(consumoEditar.getPotenciaW()));
                binding.etDuration.setText(String.valueOf(consumoEditar.getMinutosUtilizacao()));
                binding.checkEstimate.setChecked(true);
            }
        }
    }

    private double numero(String s) { return Double.parseDouble(s.trim().replace(',', '.')); }

    private void atualizarEstimativa() {
        if (!binding.checkEstimate.isChecked()) return;
        try {
            double kwh = EnergyCalculator.calcularKwh(numero(binding.etPower.getText().toString()), numero(binding.etDuration.getText().toString()));
            binding.etKwh.setText(BigDecimal.valueOf(kwh).stripTrailingZeros().toPlainString().replace('.', ','));
            binding.tvEstimate.setText(String.format(Locale.forLanguageTag("pt-PT"), "Consumo estimado: %.4f kWh", kwh));
        } catch (IllegalArgumentException e) {
            binding.etKwh.setText("");
            binding.tvEstimate.setText("Introduza a potência em W e o tempo em minutos.");
        }
    }

    @Override protected void onSaveInstanceState(Bundle state) {
        super.onSaveInstanceState(state);
        state.putString("idNovo", idNovo);
        state.putString("equipamentoId", equipamentoId);
        state.putInt("ano", ano);
        state.putInt("mes", mes);
        state.putInt("dia", dia);
    }

    private void configurarSpinner() {
        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_spinner_dropdown_item,
                ConsumptionCategory.TODAS
        );
        binding.spCategoria.setAdapter(adapter);
    }

    private void configurarDatePicker() {
        Calendar c = Calendar.getInstance();
        ano = c.get(Calendar.YEAR);
        mes = c.get(Calendar.MONTH);
        dia = c.get(Calendar.DAY_OF_MONTH);

        atualizarCampoData();

        binding.btnPickDate.setOnClickListener(v -> abrirDatePickerDialog());
        binding.etData.setOnClickListener(v -> abrirDatePickerDialog());
    }

    private void abrirDatePickerDialog() {
        DatePickerDialog dialog = new DatePickerDialog(
                this,
                (view, year, month, dayOfMonth) -> {
                    ano = year;
                    mes = month;
                    dia = dayOfMonth;
                    atualizarCampoData();
                },
                ano, mes, dia
        );
        dialog.getDatePicker().setMaxDate(System.currentTimeMillis());
        dialog.show();
    }

    private void atualizarCampoData() {
        String dataStr = String.format(Locale.getDefault(), "%02d/%02d/%04d", dia, mes + 1, ano);
        binding.etData.setText(dataStr);
    }

    private void carregarDadosEdicao() {
        if (getIntent().hasExtra(EXTRA_CONSUMO)) {
            consumoEditar = (Consumption) getIntent().getSerializableExtra(EXTRA_CONSUMO);
            if (consumoEditar != null) {
                binding.tvHeaderTitle.setText(R.string.title_editar_consumo);
                binding.etNomeEquipamento.setText(consumoEditar.getNomeEquipamento());
                binding.etKwh.setText(BigDecimal.valueOf(consumoEditar.getKwh()).stripTrailingZeros().toPlainString().replace('.', ','));
                LocalDate dataOriginal = EnergyCalculator.parseDate(consumoEditar.getDataIso());
                if (dataOriginal != null) {
                    ano = dataOriginal.getYear();
                    mes = dataOriginal.getMonthValue() - 1;
                    dia = dataOriginal.getDayOfMonth();
                    atualizarCampoData();
                }

                for (int i = 0; i < ConsumptionCategory.TODAS.length; i++) {
                    if (ConsumptionCategory.TODAS[i].equalsIgnoreCase(consumoEditar.getCategoria())) {
                        binding.spCategoria.setSelection(i);
                        break;
                    }
                }
            }
        }
    }

    private void configurarBotoes() {
        binding.btnBack.setOnClickListener(v -> finish());
        binding.btnGuardar.setOnClickListener(v -> guardarConsumo());
    }

    private void guardarConsumo() {
        if (guardarEmCurso) return;
        String nome = binding.etNomeEquipamento.getText().toString().trim();
        String categoria = binding.spCategoria.getSelectedItem() != null ?
                binding.spCategoria.getSelectedItem().toString() : ConsumptionCategory.OUTROS;
        String kwhStr = binding.etKwh.getText().toString().trim();

        if (nome.length() > 120) { binding.etNomeEquipamento.setError("O nome deve ter até 120 caracteres."); return; }
        if (nome.isEmpty()) {
            binding.etNomeEquipamento.setError(getString(R.string.msg_campo_obrigatorio));
            binding.etNomeEquipamento.requestFocus();
            return;
        }

        if (kwhStr.isEmpty()) {
            binding.etKwh.setError(getString(R.string.msg_campo_obrigatorio));
            binding.etKwh.requestFocus();
            return;
        }

        double kwh;
        try {
            kwh = Double.parseDouble(kwhStr.replace(",", "."));
            if (!Double.isFinite(kwh) || kwh <= 0 || kwh > 100000000) {
                binding.etKwh.setError(getString(R.string.msg_valor_invalido));
                binding.etKwh.requestFocus();
                return;
            }
        } catch (NumberFormatException e) {
            binding.etKwh.setError(getString(R.string.msg_valor_invalido));
            binding.etKwh.requestFocus();
            return;
        }

        LocalDate dataConsumo = LocalDate.of(ano, mes + 1, dia);
        if (dataConsumo.isAfter(LocalDate.now())) {
            binding.etData.setError(getString(R.string.msg_valor_invalido));
            return;
        }

        // Mantém a potência e duração originais, mesmo que o equipamento seja alterado depois.
        boolean editar = consumoEditar != null;
        Consumption registo = new Consumption(editar ? consumoEditar.getId() : idNovo, nome, categoria, kwh,
                dataConsumo.toString(), editar ? consumoEditar.getTimestamp() : System.currentTimeMillis());
        registo.setEquipamentoId(equipamentoId);
        if (binding.checkEstimate.isChecked()) {
            try {
                double potencia = numero(binding.etPower.getText().toString());
                double minutos = numero(binding.etDuration.getText().toString());
                if (potencia > 100000000 || minutos > 100000000) throw new IllegalArgumentException();
                registo.setKwh(EnergyCalculator.calcularKwh(potencia, minutos));
                if (registo.getKwh() > 100000000) throw new IllegalArgumentException();
                registo.setPotenciaW(potencia);
                registo.setMinutosUtilizacao(minutos);
            } catch (IllegalArgumentException e) {
                Toast.makeText(this, "Potência ou duração inválida.", Toast.LENGTH_LONG).show();
                return;
            }
        }
        String uid = firebaseHelper.getCurrentUserId();
        if (uid == null) { irParaLogin(); return; }
        guardarEmCurso = true;
        binding.btnGuardar.setEnabled(false);
        binding.btnGuardar.setText("A guardar…");
        FirestoreData.guardarConsumo(uid, registo, editar).addOnCompleteListener(task -> {
            if (isFinishing() || isDestroyed() || !uid.equals(firebaseHelper.getCurrentUserId())) return;
            guardarEmCurso = false;
            binding.btnGuardar.setEnabled(true);
            binding.btnGuardar.setText(R.string.btn_guardar_consumo);
            if (task.isSuccessful()) {
                Toast.makeText(this, R.string.msg_guardado_sucesso, Toast.LENGTH_SHORT).show();
                finish();
            } else Toast.makeText(this, "Não foi possível guardar. Verifique a Internet e o histórico antes de repetir.", Toast.LENGTH_LONG).show();
        });
    }

    private void irParaLogin() {
        Intent intent = new Intent(this, LoginActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
}
