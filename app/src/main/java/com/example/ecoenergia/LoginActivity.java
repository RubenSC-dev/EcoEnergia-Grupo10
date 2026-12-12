package com.example.ecoenergia;

import android.content.Intent;
import android.os.Bundle;
import android.text.InputType;
import android.util.Patterns;
import android.view.View;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.example.ecoenergia.databinding.ActivityLoginBinding;
import com.example.ecoenergia.model.FirebaseHelper;
import com.example.ecoenergia.model.User;
import com.example.ecoenergia.util.ScreenHelper;

public class LoginActivity extends AppCompatActivity {

    private ActivityLoginBinding binding;
    private FirebaseHelper firebaseHelper;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        firebaseHelper = FirebaseHelper.getInstance();

        binding = ActivityLoginBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        ScreenHelper.setupEdgeToEdgeSingle(binding.headerLayout, binding.getRoot());

        configurarInterface();
        if (firebaseHelper.isLoggedIn()) {
            setCarregando(true);
            verificarPerfil();
        }
    }

    private void configurarInterface() {
        // Mostra ou oculta a palavra-passe.
        binding.cbShowPassword.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (isChecked) {
                binding.etPassword.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD);
            } else {
                binding.etPassword.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
            }
            binding.etPassword.setSelection(binding.etPassword.getText().length());
        });

        // Botão Iniciar Sessão
        binding.btnLogin.setOnClickListener(v -> efetuarLogin());

        // Link para Criar Conta
        binding.tvGoToRegister.setOnClickListener(v -> {
            startActivity(new Intent(this, RegisterActivity.class));
        });

        // Link Esqueci-me da palavra-passe
        binding.tvForgotPassword.setOnClickListener(v -> abrirDialogRecuperarPassword());
    }

    private void efetuarLogin() {
        String email = binding.etEmail.getText().toString().trim();
        String password = binding.etPassword.getText().toString();

        if (email.isEmpty()) {
            binding.etEmail.setError(getString(R.string.msg_campo_obrigatorio));
            binding.etEmail.requestFocus();
            return;
        }

        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            binding.etEmail.setError(getString(R.string.err_email_invalido));
            binding.etEmail.requestFocus();
            return;
        }

        if (password.isEmpty()) {
            binding.etPassword.setError(getString(R.string.msg_campo_obrigatorio));
            binding.etPassword.requestFocus();
            return;
        }

        setCarregando(true);

        firebaseHelper.login(email, password, task -> {
            if (task.isSuccessful() && firebaseHelper.getCurrentFirebaseUser() != null) {
                verificarPerfil();
            } else {
                setCarregando(false);
                String err = task.getException() != null ? task.getException().getLocalizedMessage() : getString(R.string.err_login_falhou);
                Toast.makeText(LoginActivity.this, getString(R.string.err_login_falhou) + "\n" + err, Toast.LENGTH_LONG).show();
            }
        });
    }

    // Só abre a área privada depois de confirmar que o perfil existe.
    private void verificarPerfil() {
        firebaseHelper.ensureUserProfileExists(firebaseHelper.getCurrentFirebaseUser(), new FirebaseHelper.OnProfileLoadedCallback() {
            @Override
            public void onSuccess(User user) {
                if (isFinishing() || isDestroyed()) return;
                setCarregando(false);
                irParaMain();
            }

            @Override
            public void onError(String message) {
                if (isFinishing() || isDestroyed()) return;
                firebaseHelper.logout();
                setCarregando(false);
                Toast.makeText(LoginActivity.this, message + " Tente iniciar sessão novamente.", Toast.LENGTH_LONG).show();
            }
        });
    }

    private void abrirDialogRecuperarPassword() {
        final EditText etEmailDialog = new EditText(this);
        etEmailDialog.setHint(R.string.hint_email);
        etEmailDialog.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);
        String currentEmail = binding.etEmail.getText().toString().trim();
        if (!currentEmail.isEmpty()) {
            etEmailDialog.setText(currentEmail);
        }

        new AlertDialog.Builder(this)
                .setTitle(R.string.title_recuperar_password)
                .setMessage(R.string.msg_recuperar_instrucoes)
                .setView(etEmailDialog)
                .setPositiveButton(R.string.btn_enviar_email_recuperacao, (dialog, which) -> {
                    String emailRecuperar = etEmailDialog.getText().toString().trim();
                    if (emailRecuperar.isEmpty() || !Patterns.EMAIL_ADDRESS.matcher(emailRecuperar).matches()) {
                        Toast.makeText(this, R.string.err_email_invalido, Toast.LENGTH_SHORT).show();
                        return;
                    }

                    firebaseHelper.sendPasswordResetEmail(emailRecuperar, task -> {
                        if (task.isSuccessful()) {
                            Toast.makeText(this, R.string.msg_email_recuperacao_enviado, Toast.LENGTH_LONG).show();
                        } else {
                            String err = task.getException() != null ? task.getException().getLocalizedMessage() : "";
                            Toast.makeText(this, "Erro ao enviar email: " + err, Toast.LENGTH_LONG).show();
                        }
                    });
                })
                .setNegativeButton("Cancelar", null)
                .show();
    }

    private void setCarregando(boolean carregando) {
        binding.pbLoading.setVisibility(carregando ? View.VISIBLE : View.GONE);
        binding.btnLogin.setEnabled(!carregando);
        binding.tvGoToRegister.setEnabled(!carregando);
        binding.tvForgotPassword.setEnabled(!carregando);
    }

    private void irParaMain() {
        Intent intent = new Intent(this, MainActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
}
