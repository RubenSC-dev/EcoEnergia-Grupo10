package com.example.ecoenergia.model;

import com.google.android.gms.tasks.OnCompleteListener;
import com.google.firebase.auth.AuthResult;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.auth.UserProfileChangeRequest;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

// Centraliza a autenticação e o acesso ao perfil na base de dados.
public class FirebaseHelper {
    private static FirebaseHelper instance;
    private final FirebaseAuth mAuth;
    private final FirebaseFirestore mFirestore;

    public interface OnRegisterCallback {
        void onSuccess(User user);
        void onError(String message);
    }

    public interface OnProfileLoadedCallback {
        void onSuccess(User user);
        void onError(String message);
    }

    private FirebaseHelper() {
        mAuth = FirebaseAuth.getInstance();
        mFirestore = FirebaseFirestore.getInstance();
    }

    public static synchronized FirebaseHelper getInstance() {
        if (instance == null) instance = new FirebaseHelper();
        return instance;
    }

    public boolean isLoggedIn() { return mAuth.getCurrentUser() != null; }
    public FirebaseUser getCurrentFirebaseUser() { return mAuth.getCurrentUser(); }

    public String getCurrentUserId() {
        FirebaseUser user = mAuth.getCurrentUser();
        return user != null ? user.getUid() : null;
    }

    public void login(String email, String password, OnCompleteListener<AuthResult> listener) {
        mAuth.signInWithEmailAndPassword(email, password).addOnCompleteListener(listener);
    }

    public void register(String email, String password, String nome, OnRegisterCallback callback) {
        mAuth.createUserWithEmailAndPassword(email, password).addOnCompleteListener(task -> {
            if (!task.isSuccessful() || task.getResult() == null || task.getResult().getUser() == null) {
                callback.onError("Não foi possível criar a conta. Verifique o email e a palavra-passe.");
                return;
            }
            FirebaseUser firebaseUser = task.getResult().getUser();
            // Guarda também o nome no Authentication para recuperar um perfil em falta.
            UserProfileChangeRequest profile = new UserProfileChangeRequest.Builder().setDisplayName(nome).build();
            firebaseUser.updateProfile(profile).addOnCompleteListener(profileTask -> {
                User newUser = new User(firebaseUser.getUid(), nome, firebaseUser.getEmail() == null ? email : firebaseUser.getEmail(), System.currentTimeMillis());
                criarPerfilSeNecessario(newUser, new OnProfileLoadedCallback() {
                    @Override public void onSuccess(User user) { callback.onSuccess(user); }
                    @Override public void onError(String message) {
                        if (firebaseUser.getUid().equals(getCurrentUserId())) logout();
                        callback.onError("A conta foi criada, mas o perfil não foi guardado. Inicie sessão para voltar a tentar.");
                    }
                });
            });
        });
    }

    public void ensureUserProfileExists(FirebaseUser firebaseUser, OnProfileLoadedCallback callback) {
        if (firebaseUser == null || !firebaseUser.getUid().equals(getCurrentUserId())) {
            callback.onError("Nenhum utilizador autenticado.");
            return;
        }
        String uid = firebaseUser.getUid();
        mFirestore.collection("users").document(uid).get(com.google.firebase.firestore.Source.SERVER).addOnCompleteListener(task -> {
            if (!task.isSuccessful() || task.getResult() == null) {
                callback.onError("Não foi possível consultar o perfil.");
                return;
            }
            if (!uid.equals(getCurrentUserId())) {
                callback.onError("A sessão mudou.");
                return;
            }
            DocumentSnapshot doc = task.getResult();
            if (doc.exists()) {
                try {
                    User user = doc.toObject(User.class);
                    if (user != null) {
                        user.setUid(uid);
                        callback.onSuccess(user);
                        return;
                    }
                } catch (RuntimeException e) {
                    // Não substitui um documento que não foi possível interpretar.
                }
                callback.onError("Não foi possível ler os dados do perfil.");
                return;
            }
            String nome = firebaseUser.getDisplayName();
            if (nome == null || nome.isEmpty()) nome = "Utilizador EcoEnergia";
            String email = firebaseUser.getEmail() == null ? "" : firebaseUser.getEmail();
            criarPerfilSeNecessario(new User(uid, nome, email, System.currentTimeMillis()), callback);
        });
    }

    // Cria o perfil apenas se ainda não existir; não repõe pontos ou preferências de contas existentes.
    private void criarPerfilSeNecessario(User newUser, OnProfileLoadedCallback callback) {
        String uid = newUser.getUid();
        if (!uid.equals(getCurrentUserId())) {
            callback.onError("A sessão mudou.");
            return;
        }
        DocumentReference ref = mFirestore.collection("users").document(uid);
        mFirestore.runTransaction(transaction -> {
            DocumentSnapshot doc = transaction.get(ref);
            if (doc.exists()) {
                User existing = doc.toObject(User.class);
                if (existing == null) throw new IllegalStateException("Perfil inválido");
                existing.setUid(uid);
                return existing;
            }
            transaction.set(ref, newUser.toMap());
            return newUser;
        }).addOnSuccessListener(user -> {
            if (uid.equals(getCurrentUserId())) callback.onSuccess(user);
            else callback.onError("A sessão mudou.");
        }).addOnFailureListener(e -> callback.onError("Não foi possível guardar o perfil."));
    }

    public void sendPasswordResetEmail(String email, OnCompleteListener<Void> listener) {
        mAuth.sendPasswordResetEmail(email).addOnCompleteListener(listener);
    }

    public void logout() {
        mAuth.signOut();
        ConsumptionManager.getInstance().clearSession();
    }
}
