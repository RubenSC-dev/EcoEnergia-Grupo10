package com.example.ecoenergia;

import android.content.Intent;
import android.os.Bundle;
import android.text.InputType;
import android.text.method.DigitsKeyListener;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.ecoenergia.databinding.ActivitySettingsBinding;
import com.example.ecoenergia.model.FirebaseHelper;
import com.example.ecoenergia.model.ConsumptionManager;
import com.example.ecoenergia.model.User;
import com.example.ecoenergia.model.FirestoreData;
import com.example.ecoenergia.util.ScreenHelper;
import com.google.firebase.auth.FirebaseUser;

import java.math.BigDecimal;
import java.util.Locale;

public class SettingsActivity extends AppCompatActivity {

    private ActivitySettingsBinding binding;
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

        binding = ActivitySettingsBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        configurarCampoDecimal(binding.etPrecoKwh);
        configurarCampoDecimal(binding.etFatorEmissao);

        consumptionManager = ConsumptionManager.getInstance();
        FirebaseUser currentUser = firebaseHelper.getCurrentFirebaseUser();
        if (currentUser != null) {
            consumptionManager.resetForUser(currentUser.getUid());
        }

        // Evita a sobreposição com as barras do Android.
        ScreenHelper.setupEdgeToEdgeSingle(binding.headerLayout, binding.scrollView);

        carregarDadosUtilizador();
        configurarBotoes();
        binding.btnGuardarDefinicoes.setEnabled(false);
        consumptionManager.carregarDados(ok -> {
            if (isFinishing() || isDestroyed()) return;
            if (ok) {
                carregarValoresConfiguracao();
                binding.btnGuardarDefinicoes.setEnabled(true);
            } else Toast.makeText(this, "Não foi possível carregar as definições. Volte a tentar.", Toast.LENGTH_LONG).show();
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (!isFinishing() && !firebaseHelper.isLoggedIn()) irParaLogin();
    }

    private void carregarDadosUtilizador() {
        FirebaseUser fbUser = firebaseHelper.getCurrentFirebaseUser();
        if (fbUser != null) {
            binding.tvUserEmail.setText(fbUser.getEmail());

            firebaseHelper.ensureUserProfileExists(fbUser, new FirebaseHelper.OnProfileLoadedCallback() {
                @Override
                public void onSuccess(User user) {
                    if (user != null && user.getNome() != null && !user.getNome().isEmpty()) {
                        String userStr = String.format(ptLocale, "%s\n(%s)", user.getNome(), user.getEmail());
                        binding.tvUserEmail.setText(userStr);
                    }
                }

                @Override
                public void onError(String message) {
                    // Mantém o email do FirebaseUser
                }
            });
        }
    }

    private void carregarValoresConfiguracao() {
        binding.etPrecoKwh.setText(formatarDecimal(consumptionManager.getPrecoKwh()));
        binding.etFatorEmissao.setText(formatarDecimal(consumptionManager.getFatorEmissaoCo2()));
    }

    private void configurarCampoDecimal(EditText campo) {
        campo.setKeyListener(DigitsKeyListener.getInstance("0123456789,."));
        campo.setRawInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
    }

    static String formatarDecimal(double valor) {
        return BigDecimal.valueOf(valor).stripTrailingZeros().toPlainString().replace('.', ',');
    }

    private void configurarBotoes() {
        binding.btnBack.setOnClickListener(v -> finish());

        binding.btnGuardarDefinicoes.setOnClickListener(v -> {
            String precoStr = binding.etPrecoKwh.getText().toString().trim().replace(",", ".");
            String fatorStr = binding.etFatorEmissao.getText().toString().trim().replace(",", ".");

            try {
                double preco = Double.parseDouble(precoStr);
                double fator = Double.parseDouble(fatorStr);

                if (!Double.isFinite(preco) || !Double.isFinite(fator) || preco <= 0 || fator <= 0 || preco > 1000 || fator > 1000) {
                    Toast.makeText(this, "Introduza valores positivos até 1000.", Toast.LENGTH_SHORT).show();
                    return;
                }

                String uid = firebaseHelper.getCurrentUserId();
                if (uid == null) { irParaLogin(); return; }
                binding.btnGuardarDefinicoes.setEnabled(false);
                FirestoreData.guardarPreferencias(uid, preco, fator).addOnCompleteListener(task -> {
                    if (isFinishing() || isDestroyed() || !uid.equals(firebaseHelper.getCurrentUserId())) return;
                    binding.btnGuardarDefinicoes.setEnabled(true);
                    if (task.isSuccessful()) {
                        consumptionManager.setPrecoKwh(preco);
                        consumptionManager.setFatorEmissaoCo2(fator);
                        Toast.makeText(this, R.string.msg_guardado_sucesso, Toast.LENGTH_SHORT).show();
                        finish();
                    } else Toast.makeText(this, "Não foi possível guardar. Verifique a Internet.", Toast.LENGTH_LONG).show();
                });

            } catch (NumberFormatException e) {
                Toast.makeText(this, R.string.msg_valor_invalido, Toast.LENGTH_SHORT).show();
            }
        });

        // Termina a sessão e limpa os dados temporários.
        binding.btnLogout.setOnClickListener(v -> {
            firebaseHelper.logout();
            Toast.makeText(this, "Sessão terminada com sucesso.", Toast.LENGTH_SHORT).show();
            irParaLogin();
        });
    }

    private void irParaLogin() {
        Intent intent = new Intent(this, LoginActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

}
