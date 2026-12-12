package com.example.ecoenergia.model;

import com.google.android.gms.tasks.Task;
import com.google.firebase.firestore.*;
import java.util.HashMap;
import java.util.Map;

// O fórum usa uma coleção partilhada, separada dos dados privados de cada conta.
public final class ForumRepository {
    public static final String[] CATEGORIES = {"Dúvidas", "Poupança", "Equipamentos", "Experiências", "Outros"};
    private ForumRepository() { }
    private static FirebaseFirestore db() { return FirebaseFirestore.getInstance(); }
    private static CollectionReference posts() { return db().collection("posts"); }
    private static DocumentReference post(String id) { return posts().document(id); }
    private static String uid() {
        String uid = FirebaseHelper.getInstance().getCurrentUserId();
        if (uid == null) throw new IllegalStateException("Sessão inválida");
        return uid;
    }
    public static Task<QuerySnapshot> listar() { return posts().orderBy("data", Query.Direction.DESCENDING).limit(100).get(Source.SERVER); }
    public static Task<DocumentSnapshot> ler(String id) { return post(id).get(Source.SERVER); }
    public static Task<QuerySnapshot> comentarios(String id) { return post(id).collection("comments").orderBy("data",Query.Direction.ASCENDING).limitToLast(100).get(Source.SERVER); }
    public static Task<DocumentSnapshot> meuGosto(String id) { return post(id).collection("likes").document(uid()).get(Source.SERVER); }
    public static Task<AggregateQuerySnapshot> totalGostos(String id) { return post(id).collection("likes").count().get(AggregateSource.SERVER); }

    private static Map<String,Object> autor(DocumentSnapshot perfil, String uid) {
        if (!perfil.exists()) throw new IllegalStateException("Perfil inexistente");
        Map<String,Object> dados = new HashMap<>();
        dados.put("autorId",uid); dados.put("autorNome",perfil.getString("nome"));
        Long pontos = perfil.getLong("pontosVerdes");
        dados.put("medalha",PointsManager.medalha(pontos == null ? 0 : pontos.intValue()));
        dados.put("data",FieldValue.serverTimestamp());
        return dados;
    }

    public static Task<Void> publicar(String id, String titulo, String texto, String categoria) {
        String uid = uid();
        DocumentReference ref = post(id);
        return db().runTransaction(t -> {
            // Uma nova tentativa do mesmo formulário utiliza a mesma publicação.
            DocumentSnapshot anterior = t.get(ref);
            if (anterior.exists()) {
                if (!uid.equals(anterior.getString("autorId")) || Boolean.TRUE.equals(anterior.getBoolean("deleted"))) {
                    throw new IllegalStateException("Publicação indisponível");
                }
                t.update(ref, "titulo", titulo, "texto", texto, "categoria", categoria);
                return null;
            }
            DocumentSnapshot perfil = t.get(db().collection("users").document(uid));
            Map<String, Object> dados = autor(perfil, uid);
            dados.put("titulo", titulo);
            dados.put("texto", texto);
            dados.put("categoria", categoria);
            dados.put("deleted", false);
            t.set(ref, dados);
            return null;
        });
    }
    public static Task<Void> editar(String id,String titulo,String texto,String categoria) {
        DocumentReference ref=post(id); String uid=uid();
        return db().runTransaction(t -> {
            if (!uid.equals(t.get(ref).getString("autorId"))) throw new IllegalStateException("Sem permissão");
            t.update(ref,"titulo",titulo,"texto",texto,"categoria",categoria); return null;
        });
    }
    // Ao eliminar a publicação, as regras impedem acesso às antigas subcoleções.
    public static Task<Void> eliminar(String id) {
        DocumentReference ref=post(id); String uid=uid();
        return db().runTransaction(t -> {
            if (!uid.equals(t.get(ref).getString("autorId"))) throw new IllegalStateException("Sem permissão");
            Map<String,Object> removido = new HashMap<>(); removido.put("autorId",uid); removido.put("deleted",true);
            t.set(ref,removido); return null;
        });
    }
    public static Task<Void> comentar(String id,String texto) {
        String uid=uid(); DocumentReference ref=post(id).collection("comments").document();
        return db().runTransaction(t -> {
            if (!t.get(post(id)).exists()) throw new IllegalStateException("Publicação eliminada");
            Map<String,Object> dados=autor(t.get(db().collection("users").document(uid)),uid);
            dados.put("texto",texto); t.set(ref,dados); return null;
        });
    }
    public static Task<Void> editarComentario(String id,String comentario,String texto) {
        String uid=uid(); DocumentReference ref=post(id).collection("comments").document(comentario);
        return db().runTransaction(t -> {
            if (!uid.equals(t.get(ref).getString("autorId"))) throw new IllegalStateException("Sem permissão");
            t.update(ref,"texto",texto); return null;
        });
    }
    public static Task<Void> eliminarComentario(String id,String comentario) {
        String uid=uid(); DocumentReference ref=post(id).collection("comments").document(comentario);
        return db().runTransaction(t -> {
            if (!uid.equals(t.get(ref).getString("autorId"))) throw new IllegalStateException("Sem permissão");
            t.delete(ref); return null;
        });
    }
    public static Task<Void> alternarGosto(String id) {
        String uid=uid(); DocumentReference ref=post(id).collection("likes").document(uid);
        return db().runTransaction(t -> {
            if (!t.get(post(id)).exists()) throw new IllegalStateException("Publicação eliminada");
            if (t.get(ref).exists()) t.delete(ref); else {
                Map<String,Object> dados=new HashMap<>(); dados.put("data",FieldValue.serverTimestamp()); t.set(ref,dados);
            }
            return null;
        });
    }
    public static Task<Boolean> denunciar(String id,String motivo) {
        String uid=uid(); DocumentReference ref=db().collection("users").document(uid).collection("denuncias").document(id);
        return db().runTransaction(t -> {
            if (!t.get(post(id)).exists()) throw new IllegalStateException("Publicação eliminada");
            if (t.get(ref).exists()) return false;
            Map<String,Object> dados=new HashMap<>(); dados.put("postId",id); dados.put("autorId",uid);
            dados.put("motivo",motivo); dados.put("data",FieldValue.serverTimestamp()); t.set(ref,dados); return true;
        });
    }
}
