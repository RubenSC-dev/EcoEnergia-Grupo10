package com.example.ecoenergia;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.example.ecoenergia.databinding.ActivityMainBinding;
import com.example.ecoenergia.model.FirebaseHelper;
import com.example.ecoenergia.model.ConsumptionCategory;
import com.example.ecoenergia.model.ConsumptionManager;
import com.example.ecoenergia.util.ScreenHelper;
import com.google.firebase.auth.FirebaseUser;

import java.util.Locale;
import java.util.Map;

public class MainActivity extends AppCompatActivity {

    private ActivityMainBinding binding;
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

        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        consumptionManager = ConsumptionManager.getInstance();
        FirebaseUser currentUser = firebaseHelper.getCurrentFirebaseUser();
        if (currentUser != null) {
            consumptionManager.resetForUser(currentUser.getUid());
        }

        // Evita a sobreposição com as barras do Android.
        ScreenHelper.setupEdgeToEdge(binding.headerLayout, binding.bottomNavigation);

        configurarNavegacao();
        configurarBotoes();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (isFinishing() || binding == null) return;
        if (!firebaseHelper.isLoggedIn()) {
            irParaLogin();
            return;
        }
        binding.bottomNavigation.setSelectedItemId(R.id.navigation_inicio);
        consumptionManager.carregarDados(ok -> {
            if (isFinishing() || isDestroyed()) return;
            atualizarInterface();
            binding.tvSyncStatus.setText(ok ? "Estimativas dos consumos registados" : "Sem atualização online. Os dados apresentados podem estar incompletos.");
        });
        binding.tvSyncStatus.setText("A consultar o Firestore…");
    }

    private void configurarNavegacao() {
        binding.bottomNavigation.setSelectedItemId(R.id.navigation_inicio);
        binding.bottomNavigation.setOnItemSelectedListener(item -> {
            int itemId = item.getItemId();
            if (itemId == R.id.navigation_inicio) {
                return true;
            } else if (itemId == R.id.navigation_pegada) {
                startActivity(new Intent(this, CarbonFootprintActivity.class));
                overridePendingTransition(0, 0);
                return true;
            } else if (itemId == R.id.navigation_pontos) {
                startActivity(new Intent(this, GreenPointsActivity.class));
                overridePendingTransition(0, 0);
                return true;
            }
            if (itemId == R.id.navigation_community) {
                startActivity(new Intent(this, CommunityActivity.class));
                overridePendingTransition(0, 0);
                return true;
            }
            return false;
        });
    }

    private void configurarBotoes() {
        binding.btnRegistarConsumo.setOnClickListener(v -> {
            Intent intent = new Intent(this, AddConsumptionActivity.class);
            startActivity(intent);
        });

        binding.btnEquipamentos.setOnClickListener(v -> startActivity(new Intent(this, EquipmentActivity.class)));
        binding.btnHistorico.setOnClickListener(v -> startActivity(new Intent(this, HistoryActivity.class)));
        binding.btnSettings.setOnClickListener(v -> {
            Intent intent = new Intent(this, SettingsActivity.class);
            startActivity(intent);
        });
    }

    private void atualizarInterface() {
        double totalKwh = consumptionManager.getTotalKwhMes();
        double custoEuros = consumptionManager.getCustoEstimadoMes();

        // Formatação em Português de Portugal (ex: 132,0 kWh e 27,72 €)
        binding.tvTotalKwh.setText(String.format(ptLocale, "%.1f kWh", totalKwh));
        binding.tvCustoEstimado.setText(String.format(ptLocale, "%.2f €", custoEuros));

        // Gráfico de Barras
        float[] historico = consumptionManager.getHistoricoConsumoMensal();
        String[] meses = consumptionManager.getMesesHistorico();
        binding.chartConsumo.setData(historico, meses, 0);

        renderizarCategorias();
    }

    private void renderizarCategorias() {
        binding.layoutCategorias.removeAllViews();

        Map<String, Double> percentagens = consumptionManager.getPercentagemPorCategoria();
        LayoutInflater inflater = LayoutInflater.from(this);

        for (String cat : ConsumptionCategory.TODAS) {
            double percent = percentagens.getOrDefault(cat, 0.0);
            if (percent <= 0) continue;

            View item = inflater.inflate(R.layout.item_category, binding.layoutCategorias, false);
            ImageView imgIcon = item.findViewById(R.id.imgCategoriaIcon);
            TextView tvNome = item.findViewById(R.id.tvCategoriaNome);
            ProgressBar pbPercent = item.findViewById(R.id.pbCategoriaPercent);
            TextView tvPercent = item.findViewById(R.id.tvCategoriaPercent);

            imgIcon.setImageResource(ConsumptionCategory.getIconResId(cat));
            tvNome.setText(cat);
            pbPercent.setProgress((int) Math.round(percent));
            tvPercent.setText(String.format(ptLocale, "%d%%", (int) Math.round(percent)));

            binding.layoutCategorias.addView(item);
        }

        // Mensagem de estado vazio adequada quando ainda não existem consumos registados
        if (binding.layoutCategorias.getChildCount() == 0) {
            TextView tvVazio = new TextView(this);
            tvVazio.setText("Ainda não existem consumos registados.\nRegiste o seu primeiro consumo.");
            tvVazio.setTextColor(getColor(R.color.text_medium));
            tvVazio.setTextSize(14);
            tvVazio.setPadding(0, 16, 0, 16);
            binding.layoutCategorias.addView(tvVazio);
        }
    }

    private void irParaLogin() {
        Intent intent = new Intent(this, LoginActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
}
