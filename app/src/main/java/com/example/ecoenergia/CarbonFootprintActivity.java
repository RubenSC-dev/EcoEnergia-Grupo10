package com.example.ecoenergia;

import android.content.Intent;
import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;

import com.example.ecoenergia.databinding.ActivityCarbonFootprintBinding;
import com.example.ecoenergia.model.FirebaseHelper;
import com.example.ecoenergia.model.ConsumptionManager;
import com.example.ecoenergia.util.ScreenHelper;
import com.google.firebase.auth.FirebaseUser;

import java.util.Locale;

public class CarbonFootprintActivity extends AppCompatActivity {

    private ActivityCarbonFootprintBinding binding;
    private FirebaseHelper firebaseHelper;
    private ConsumptionManager consumptionManager;

    private final Locale ptLocale = Locale.forLanguageTag("pt-PT");

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        firebaseHelper = FirebaseHelper.getInstance();
        if (!firebaseHelper.isLoggedIn()) {
            irParaLogin();
            return;
        }

        binding = ActivityCarbonFootprintBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        consumptionManager = ConsumptionManager.getInstance();
        FirebaseUser currentUser = firebaseHelper.getCurrentFirebaseUser();
        if (currentUser != null) {
            consumptionManager.resetForUser(currentUser.getUid());
        }

        // Evita a sobreposição com as barras do Android.
        ScreenHelper.setupEdgeToEdge(binding.headerLayout, binding.bottomNavigation);

        configurarNavegacao();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (isFinishing() || binding == null) return;
        if (!firebaseHelper.isLoggedIn()) {
            irParaLogin();
            return;
        }
        binding.bottomNavigation.setSelectedItemId(R.id.navigation_pegada);
        consumptionManager.carregarDados(ok -> {
            if (isFinishing() || isDestroyed()) return;
            atualizarInterface();
            binding.tvSyncStatus.setText(ok ? "Estimativas dos consumos registados" : "Sem atualização online. Os dados apresentados podem estar incompletos.");
        });
        binding.tvSyncStatus.setText("A consultar o Firestore…");
    }

    private void configurarNavegacao() {
        binding.bottomNavigation.setSelectedItemId(R.id.navigation_pegada);
        binding.bottomNavigation.setOnItemSelectedListener(item -> {
            int itemId = item.getItemId();
            if (itemId == R.id.navigation_inicio) {
                Intent intent = new Intent(this, MainActivity.class);
                intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
                startActivity(intent);
                overridePendingTransition(0, 0);
                finish();
                return true;
            } else if (itemId == R.id.navigation_pegada) {
                return true;
            } else if (itemId == R.id.navigation_pontos) {
                startActivity(new Intent(this, GreenPointsActivity.class));
                overridePendingTransition(0, 0);
                finish();
                return true;
            }
            if (itemId == R.id.navigation_community) {
                startActivity(new Intent(this, CommunityActivity.class));
                overridePendingTransition(0, 0);
                finish();
                return true;
            }
            return false;
        });
    }

    private void atualizarInterface() {
        double emissoesCo2 = consumptionManager.getEmissoesCo2Kg();
        int kmCarro = consumptionManager.getEquivalenteKmCarro();

        // Formatação em Português de Portugal (ex: 0,0 kg CO2)
        binding.tvEmissoesCo2.setText(String.format(ptLocale, "%.1f kg CO₂", emissoesCo2));
        binding.tvEquivalenteKm.setText(String.format(ptLocale, "Equivalente a cerca de %d km de carro", kmCarro));

        float[] historico = consumptionManager.getHistoricoEmissoesMensal();
        String[] meses = consumptionManager.getMesesHistorico();
        binding.chartEmissoes.setData(historico, meses, 0);
        // Compara períodos equivalentes: do dia 1 até ao dia atual, não um mês parcial com um mês inteiro.
        java.time.LocalDate hoje = java.time.LocalDate.now();
        java.time.LocalDate anterior = hoje.minusMonths(1);
        double referencia = 0;
        for (com.example.ecoenergia.model.Consumption c : com.example.ecoenergia.model.EnergyCalculator.filtrarPorDatas(consumptionManager.getConsumos(), anterior.withDayOfMonth(1), anterior)) referencia += c.getKwh();
        double atual = consumptionManager.getTotalKwhMes();
        if (referencia > 0 && atual > 0) {
            double diferenca = (atual - referencia) / referencia * 100;
            binding.tvComparison.setText(String.format(ptLocale, "%+.1f%% face ao mesmo período do mês anterior (registos estimados, mesmo fator de emissão).", diferenca));
        } else binding.tvComparison.setText("Ainda não existem registos suficientes nos dois períodos para comparar.");
    }

    private void irParaLogin() {
        Intent intent = new Intent(this, LoginActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
}
