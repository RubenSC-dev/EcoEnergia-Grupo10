package com.example.ecoenergia;

import android.content.Intent;
import android.os.Bundle;
import android.text.InputType;
import android.util.Patterns;
import android.view.View;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.ecoenergia.databinding.ActivityRegisterBinding;
import com.example.ecoenergia.model.FirebaseHelper;
import com.example.ecoenergia.model.User;
import com.example.ecoenergia.util.ScreenHelper;

public class RegisterActivity extends AppCompatActivity {

    private ActivityRegisterBinding binding;
    private FirebaseHelper firebaseHelper;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityRegisterBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        ScreenHelper.setupEdgeToEdgeSingle(binding.headerLayout, binding.getRoot());

        firebaseHelper = FirebaseHelper.getInstance();

        configurarInterface();
    }

    private void configurarInterface() {
        // Mostra ou oculta a palavra-passe.
        binding.cbShowPassword.setOnCheckedChangeListener((buttonView, isChecked) -> {
            int inputType = isChecked ?
                    (InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD) :
                    (InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);

            binding.etPassword.setInputType(inputType);
            binding.etConfirmPassword.setInputType(inputType);

            binding.etPassword.setSelection(binding.etPassword.getText().length());
            binding.etConfirmPassword.setSelection(binding.etConfirmPassword.getText().length());
        });

        // Botão Criar Conta
        binding.btnRegister.setOnClickListener(v -> efetuarRegisto());

        // Link para Voltar ao Login
        binding.tvGoToLogin.setOnClickListener(v -> {
            startActivity(new Intent(this, LoginActivity.class));
            finish();
        });
    }

    private void efetuarRegisto() {
        String nome = binding.etNome.getText().toString().trim();
        String email = binding.etEmail.getText().toString().trim();
        String password = binding.etPassword.getText().toString();
        String confirmPassword = binding.etConfirmPassword.getText().toString();

        if (nome.length() > 120) { binding.etNome.setError("O nome deve ter até 120 caracteres."); return; }
        if (nome.isEmpty()) {
            binding.etNome.setError(getString(R.string.msg_campo_obrigatorio));
            binding.etNome.requestFocus();
            return;
        }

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

        if (password.length() < 6) {
            binding.etPassword.setError(getString(R.string.err_password_curta));
            binding.etPassword.requestFocus();
            return;
        }

        if (!password.equals(confirmPassword)) {
            binding.etConfirmPassword.setError(getString(R.string.err_passwords_diferentes));
            binding.etConfirmPassword.requestFocus();
            return;
        }

        setCarregando(true);

        firebaseHelper.register(email, password, nome, new FirebaseHelper.OnRegisterCallback() {
            @Override
            public void onSuccess(User user) {
                if (isFinishing() || isDestroyed()) return;
                setCarregando(false);
                Toast.makeText(RegisterActivity.this, R.string.msg_conta_criada_sucesso, Toast.LENGTH_SHORT).show();

                // Abre o ecrã principal e remove o login da pilha.
                Intent intent = new Intent(RegisterActivity.this, MainActivity.class);
                intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                startActivity(intent);
                finish();
            }

            @Override
            public void onError(String message) {
                if (isFinishing() || isDestroyed()) return;
                setCarregando(false);
                Toast.makeText(RegisterActivity.this, message, Toast.LENGTH_LONG).show();
            }
        });
    }

    private void setCarregando(boolean carregando) {
        binding.pbLoading.setVisibility(carregando ? View.VISIBLE : View.GONE);
        binding.btnRegister.setEnabled(!carregando);
        binding.tvGoToLogin.setEnabled(!carregando);
    }
}
