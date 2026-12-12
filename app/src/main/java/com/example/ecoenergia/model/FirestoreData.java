package com.example.ecoenergia.model;

import com.google.android.gms.tasks.Task;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QuerySnapshot;
import com.google.firebase.firestore.Source;
import java.util.HashMap;
import java.util.Map;

// Acesso aos dados privados. O UID vem sempre da sessão autenticada.
public final class FirestoreData {
    private FirestoreData() { }

    private static DocumentReference perfil(String uid) {
        if (uid == null || !uid.equals(FirebaseHelper.getInstance().getCurrentUserId()))
            throw new IllegalStateException("Sessão inválida");
        return FirebaseFirestore.getInstance().collection("users").document(uid);
    }

    public static Task<QuerySnapshot> lerConsumos(String uid) {
        return perfil(uid).collection("consumos").get(Source.SERVER);
    }
    public static Task<QuerySnapshot> lerEquipamentos(String uid) {
        return perfil(uid).collection("equipamentos").get(Source.SERVER);
    }
    public static Task<DocumentSnapshot> lerPerfil(String uid) {
        return perfil(uid).get(Source.SERVER);
    }

    // Transações exigem ligação ao servidor e não comunicam sucesso antes da gravação.
    private static Task<Void> guardar(DocumentReference ref, Map<String, Object> dados, boolean editar) {
        return FirebaseFirestore.getInstance().runTransaction(t -> {
            DocumentSnapshot anterior = t.get(ref);
            if (editar && !anterior.exists()) throw new IllegalStateException("Registo inexistente");
            if (!editar && anterior.exists()) throw new IllegalStateException("Registo duplicado");
            t.set(ref, dados);
            return null;
        });
    }

    private static Task<Void> eliminar(DocumentReference ref) {
        return FirebaseFirestore.getInstance().runTransaction(t -> {
            t.get(ref);
            t.delete(ref);
            return null;
        });
    }

    public static Task<Void> guardarConsumo(String uid, Consumption c, boolean editar) {
        Map<String, Object> dados = new HashMap<>();
        dados.put("id", c.getId());
        dados.put("nomeEquipamento", c.getNomeEquipamento());
        dados.put("categoria", c.getCategoria());
        dados.put("kwh", c.getKwh());
        dados.put("dataIso", c.getDataIso());
        dados.put("timestamp", c.getTimestamp());
        dados.put("equipamentoId", c.getEquipamentoId());
        dados.put("potenciaW", c.getPotenciaW());
        dados.put("minutosUtilizacao", c.getMinutosUtilizacao());
        return guardar(perfil(uid).collection("consumos").document(c.getId()), dados, editar);
    }
    public static Task<Void> eliminarConsumo(String uid, String id) {
        return eliminar(perfil(uid).collection("consumos").document(id));
    }
    public static Task<Void> guardarEquipamento(String uid, Equipment e, boolean editar) {
        Map<String, Object> dados = new HashMap<>();
        dados.put("id", e.getId());
        dados.put("nome", e.getNome());
        dados.put("categoria", e.getCategoria());
        dados.put("potenciaW", e.getPotenciaW());
        return guardar(perfil(uid).collection("equipamentos").document(e.getId()), dados, editar);
    }
    public static Task<Void> eliminarEquipamento(String uid, String id) {
        return eliminar(perfil(uid).collection("equipamentos").document(id));
    }
    public static Task<Void> guardarPreferencias(String uid, double preco, double fator) {
        DocumentReference ref = perfil(uid);
        return FirebaseFirestore.getInstance().runTransaction(t -> {
            if (!t.get(ref).exists()) throw new IllegalStateException("Perfil inexistente");
            t.update(ref, "precoKwh", preco, "fatorEmissaoCo2", fator);
            return null;
        });
    }
}
