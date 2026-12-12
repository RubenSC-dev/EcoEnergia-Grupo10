package com.example.ecoenergia.model;

import com.google.firebase.firestore.DocumentSnapshot;
import java.util.ArrayList;
import java.util.List;

public final class EquipmentManager {
    private EquipmentManager() { }
    public interface OnLoaded { void done(List<Equipment> equipamentos, boolean sucesso); }

    public static void carregar(OnLoaded callback) {
        String uid = FirebaseHelper.getInstance().getCurrentUserId();
        if (uid == null) { callback.done(new ArrayList<>(), false); return; }
        FirestoreData.lerEquipamentos(uid).addOnCompleteListener(t -> {
            if (!uid.equals(FirebaseHelper.getInstance().getCurrentUserId())) return;
            List<Equipment> lista = new ArrayList<>();
            if (!t.isSuccessful()) { callback.done(lista, false); return; }
            try {
                for (DocumentSnapshot doc : t.getResult().getDocuments()) {
                    Equipment e = doc.toObject(Equipment.class);
                    if (e == null || e.getNome() == null || !Double.isFinite(e.getPotenciaW()) || e.getPotenciaW() <= 0) continue;
                    e.setId(doc.getId());
                    lista.add(e);
                }
                lista.sort((a,b) -> a.getNome().compareToIgnoreCase(b.getNome()));
                callback.done(lista, true);
            } catch (RuntimeException e) { callback.done(new ArrayList<>(), false); }
        });
    }
}
