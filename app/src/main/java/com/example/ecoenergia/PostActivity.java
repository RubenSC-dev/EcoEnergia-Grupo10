package com.example.ecoenergia;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.EditText;
import android.widget.Toast;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import com.example.ecoenergia.databinding.ActivityPostBinding;
import com.example.ecoenergia.databinding.ItemForumCommentBinding;
import com.example.ecoenergia.model.*;
import com.example.ecoenergia.util.ForumDialog;
import com.example.ecoenergia.util.MedalhasUi;
import com.example.ecoenergia.util.ScreenHelper;
import com.google.android.gms.tasks.Task;
import com.google.android.gms.tasks.Tasks;
import com.google.firebase.firestore.*;

public class PostActivity extends AppCompatActivity {
    private ActivityPostBinding binding;
    private String uid,id;
    private DocumentSnapshot publicacao;
    private boolean ocupado;
    @Override protected void onCreate(Bundle estado){
        super.onCreate(estado); uid=FirebaseHelper.getInstance().getCurrentUserId(); id=getIntent().getStringExtra("postId");
        if(uid==null){login();return;} if(id==null||id.isEmpty()){finish();return;}
        binding=ActivityPostBinding.inflate(getLayoutInflater());setContentView(binding.getRoot());ScreenHelper.setupEdgeToEdgeSingle(binding.headerLayout,binding.scrollView);
        binding.btnBack.setOnClickListener(v->finish());binding.btnRefresh.setOnClickListener(v->carregar());
        binding.btnLike.setOnClickListener(v -> alternarGosto());
        binding.btnEdit.setOnClickListener(v -> {
            if (!disponivel()) return;
            ForumDialog.mostrar(this, campo(publicacao, "titulo"), campo(publicacao, "texto"),
                    campo(publicacao, "categoria"), (titulo, texto, categoria) -> {
                        if (!ativa()) return Tasks.forException(new IllegalStateException("Sessão inválida"));
                        return ForumRepository.editar(id, titulo, texto, categoria);
                    }, this::carregar);
        });
        binding.btnDelete.setOnClickListener(v->{if(disponivel())confirmar("Eliminar publicação?",()->{bloquear(true);concluir(ForumRepository.eliminar(id),true);});});
        binding.btnReport.setOnClickListener(v->denunciar());
        binding.btnComment.setOnClickListener(v->{if(!disponivel())return;String texto=binding.etComment.getText().toString().trim();if(texto.isEmpty()||texto.length()>1000){binding.etComment.setError("Escreva até 1000 caracteres");return;} bloquear(true);
            ForumRepository.comentar(id,texto).addOnCompleteListener(t->{if(!ativa())return; if(t.isSuccessful())binding.etComment.setText("");terminar(t,false);});});
        bloquear(false);
    }
    private boolean ativa(){return uid!=null&&uid.equals(FirebaseHelper.getInstance().getCurrentUserId())&&!isFinishing()&&!isDestroyed();}
    private boolean disponivel(){return ativa()&&!ocupado&&publicacao!=null&&publicacao.exists();}
    @Override protected void onResume(){super.onResume();if(isFinishing())return;if(!ativa()){login();return;}carregar();}
    private String campo(DocumentSnapshot d,String nome){String s=d.getString(nome);return s==null?"":s;}
    private void bloquear(boolean valor){ocupado=valor;boolean ok=!valor&&publicacao!=null&&publicacao.exists(); binding.btnLike.setEnabled(ok);binding.btnEdit.setEnabled(ok);binding.btnDelete.setEnabled(ok);binding.btnReport.setEnabled(ok);binding.btnComment.setEnabled(ok);binding.btnRefresh.setEnabled(!valor);}
    private void carregar(){
        if (ocupado || !ativa()) return;
        publicacao = null;
        bloquear(true);
        binding.tvStatus.setText(R.string.forum_carregar_publicacao);
        binding.tvStatus.setVisibility(View.VISIBLE);
        binding.postCard.setVisibility(View.GONE);
        binding.thread.setVisibility(View.GONE);
        binding.btnLike.setVisibility(View.INVISIBLE);
        binding.tvEmptyComments.setVisibility(View.GONE);
        binding.listComments.removeAllViews();
        ForumRepository.ler(id).addOnCompleteListener(t->{if(!ativa())return;
            if(!t.isSuccessful()||!t.getResult().exists()||Boolean.TRUE.equals(t.getResult().getBoolean("deleted"))){bloquear(false);binding.tvStatus.setText("Publicação indisponível ou eliminada.");return;}
            publicacao = t.getResult();
            binding.tvTitle.setText(campo(publicacao, "titulo"));
            binding.tvBody.setText(campo(publicacao, "texto"));
            binding.tvAuthor.setText(campo(publicacao, "autorNome"));
            binding.tvCategory.setText(campo(publicacao, "categoria"));
            MedalhasUi.mostrar(binding.tvMedal, publicacao.getString("medalha"));
            binding.postCard.setVisibility(View.VISIBLE);
            binding.thread.setVisibility(View.VISIBLE);
            boolean minha=uid.equals(campo(publicacao,"autorId"));binding.btnEdit.setVisibility(minha?View.VISIBLE:View.GONE);binding.btnDelete.setVisibility(minha?View.VISIBLE:View.GONE);binding.btnReport.setVisibility(minha?View.GONE:View.VISIBLE);
            Task<QuerySnapshot> comentarios=ForumRepository.comentarios(id);Task<DocumentSnapshot> gosto=ForumRepository.meuGosto(id);Task<AggregateQuerySnapshot> total=ForumRepository.totalGostos(id);
            Tasks.whenAll(comentarios,gosto,total).addOnCompleteListener(x->{if(!ativa())return; bloquear(false);
                if(!x.isSuccessful()){binding.tvStatus.setText("Não foi possível carregar todas as interações. Tente atualizar.");return;}
                binding.tvStatus.setVisibility(View.GONE);
                mostrarGostos(gosto.getResult().exists(), total.getResult().getCount());
                binding.tvEmptyComments.setVisibility(comentarios.getResult().isEmpty() ? View.VISIBLE : View.GONE);
                for(DocumentSnapshot c:comentarios.getResult().getDocuments())mostrarComentario(c);
            });
        });
    }

    private void alternarGosto() {
        if (!disponivel()) return;
        bloquear(true);
        ForumRepository.alternarGosto(id).addOnCompleteListener(gravacao -> {
            if (!ativa()) return;
            if (!gravacao.isSuccessful()) {
                terminar(gravacao, false);
                return;
            }
            Task<DocumentSnapshot> gosto = ForumRepository.meuGosto(id);
            Task<AggregateQuerySnapshot> total = ForumRepository.totalGostos(id);
            Tasks.whenAll(gosto, total).addOnCompleteListener(consulta -> {
                if (!ativa()) return;
                bloquear(false);
                if (consulta.isSuccessful()) {
                    mostrarGostos(gosto.getResult().exists(), total.getResult().getCount());
                } else {
                    binding.btnLike.setVisibility(View.INVISIBLE);
                    Toast.makeText(this, R.string.forum_erro_atualizar_gostos, Toast.LENGTH_LONG).show();
                }
            });
        });
    }

    private void mostrarGostos(boolean gostou, long total) {
        int acao = gostou ? R.string.forum_retirar_gosto : R.string.forum_gostar;
        binding.btnLike.setSelected(gostou);
        binding.btnLike.setIconResource(gostou ? R.drawable.ic_heart_filled : R.drawable.ic_heart_outline);
        binding.btnLike.setText(java.text.NumberFormat.getIntegerInstance().format(total));
        binding.btnLike.setContentDescription(getResources().getQuantityString(
                R.plurals.forum_estado_gostos, total == 1 ? 1 : 2, getString(acao), total));
        binding.btnLike.setTooltipText(getString(acao));
        binding.btnLike.setVisibility(View.VISIBLE);
    }

    private void mostrarComentario(DocumentSnapshot c){
        ItemForumCommentBinding b = ItemForumCommentBinding.inflate(getLayoutInflater(), binding.listComments, false);
        b.tvAuthor.setText(campo(c, "autorNome"));
        MedalhasUi.mostrar(b.tvMedal, c.getString("medalha"));
        b.tvBody.setText(campo(c, "texto"));
        boolean meu = uid.equals(campo(c, "autorId"));
        b.commentActions.setVisibility(meu ? View.VISIBLE : View.GONE);
        b.btnEdit.setOnClickListener(v->{if(!disponivel())return;EditText e=new EditText(this);e.setText(campo(c,"texto"));AlertDialog d=new AlertDialog.Builder(this).setTitle("Editar resposta").setView(e).setNegativeButton("Cancelar",null).setPositiveButton("Guardar",null).create();d.setOnShowListener(x->d.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(w->{String texto=e.getText().toString().trim();if(texto.isEmpty()||texto.length()>1000){e.setError("Escreva até 1000 caracteres");return;}d.dismiss();if(disponivel()){bloquear(true);concluir(ForumRepository.editarComentario(id,c.getId(),texto),false);}}));d.show();});
        b.btnDelete.setOnClickListener(v->{if(disponivel())confirmar("Eliminar resposta?",()->{bloquear(true);concluir(ForumRepository.eliminarComentario(id,c.getId()),false);});});binding.listComments.addView(b.getRoot());
    }
    private void confirmar(String titulo,Runnable acao){new AlertDialog.Builder(this).setTitle(titulo).setNegativeButton("Cancelar",null).setPositiveButton("Eliminar",(d,w)->{if(disponivel())acao.run();}).show();}
    private void denunciar(){if(!disponivel())return;String[] motivos={"Conteúdo inadequado","Informação enganadora","Spam","Outro"};new AlertDialog.Builder(this).setTitle("Motivo da denúncia").setItems(motivos,(d,w)->{if(!disponivel())return;bloquear(true);ForumRepository.denunciar(id,motivos[w]).addOnCompleteListener(t->{if(!ativa())return;bloquear(false);Toast.makeText(this,t.isSuccessful()?(Boolean.TRUE.equals(t.getResult())?"Denúncia enviada para revisão.":"Já denunciou esta publicação."):"Não foi possível enviar a denúncia.",Toast.LENGTH_LONG).show();});}).show();}
    private void concluir(Task<?> t,boolean sair){t.addOnCompleteListener(x->{if(ativa())terminar(x,sair);});}
    private void terminar(Task<?> t,boolean sair){bloquear(false);if(t.isSuccessful()){if(sair)finish();else carregar();}else Toast.makeText(this,"Não foi possível concluir a operação.",Toast.LENGTH_LONG).show();}
    private void login(){Intent i=new Intent(this,LoginActivity.class);i.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TASK);startActivity(i);finish();}
}
