package com.example.ecoenergia.model;

import com.google.android.gms.tasks.Task;
import com.google.android.gms.tasks.Tasks;
import com.google.firebase.firestore.*;
import java.util.HashMap;
import java.util.Map;

public final class RewardsRepository {
    private RewardsRepository() { }
    private static DocumentReference perfil(String uid) {
        if (uid == null || !uid.equals(FirebaseHelper.getInstance().getCurrentUserId())) throw new IllegalStateException("Sessão inválida");
        return FirebaseFirestore.getInstance().collection("users").document(uid);
    }
    public static Task<QuerySnapshot> lerMetas(String uid) { return perfil(uid).collection("metas").get(Source.SERVER); }
    public static Task<QuerySnapshot> lerConquistas(String uid) { return perfil(uid).collection("conquistas").get(Source.SERVER); }
    public static Task<Void> guardarMeta(String uid, Goal meta) {
        DocumentReference ref = perfil(uid).collection("metas").document(meta.id());
        Map<String,Object> dados = new HashMap<>();
        dados.put("mes", meta.getMes()); dados.put("tipo", meta.getTipo());
        dados.put("limite", meta.getLimite()); dados.put("preco", meta.getPreco());
        return FirebaseFirestore.getInstance().runTransaction(t -> { t.get(ref); t.set(ref, dados); return null; });
    }
    // O documento da conquista e os pontos são gravados juntos, uma única vez.
    public static Task<Boolean> atribuir(String uid, String id, int pontos) {
        DocumentReference user = perfil(uid);
        DocumentReference award = user.collection("conquistas").document(id);
        Task<Boolean> transacao = FirebaseFirestore.getInstance().runTransaction(t -> {
            DocumentSnapshot anterior = t.get(award);
            if (anterior.exists()) return false;
            DocumentSnapshot conta = t.get(user);
            Long total = conta.getLong("pontosVerdes");
            if (!conta.exists() || total == null || total < 0 || total > Integer.MAX_VALUE - pontos) throw new IllegalStateException("Perfil inválido");
            Map<String,Object> dados = new HashMap<>();
            dados.put("pontos", pontos); dados.put("data", FieldValue.serverTimestamp());
            t.set(award, dados);
            t.update(user, "pontosVerdes", total + pontos, "ultimaConquista", id);
            return true;
        });
        return transacao.continueWithTask(resultado -> {
            if (resultado.isSuccessful()) return resultado;
            // Uma sessão concorrente pode ter recebido a recompensa entretanto.
            return award.get(Source.SERVER).continueWithTask(leitura -> {
                if (leitura.isSuccessful() && leitura.getResult().exists()) return Tasks.forResult(false);
                return resultado;
            });
        });
    }
}
