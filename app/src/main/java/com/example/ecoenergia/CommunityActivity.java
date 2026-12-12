package com.example.ecoenergia;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextWatcher;
import android.text.Editable;
import android.widget.*;
import android.view.View;
import androidx.appcompat.app.AppCompatActivity;
import com.example.ecoenergia.databinding.ActivityCommunityBinding;
import com.example.ecoenergia.databinding.ItemForumPostBinding;
import com.example.ecoenergia.model.*;
import com.example.ecoenergia.util.ForumDialog;
import com.example.ecoenergia.util.MedalhasUi;
import com.example.ecoenergia.util.ScreenHelper;
import com.google.android.gms.tasks.Tasks;
import com.google.firebase.firestore.DocumentSnapshot;
import java.util.*;

public class CommunityActivity extends AppCompatActivity {
    private ActivityCommunityBinding binding;
    private final List<DocumentSnapshot> lista = new ArrayList<>();
    private String uid;
    private boolean ocupado, pronto;
    @Override protected void onCreate(Bundle estado) {
        super.onCreate(estado); uid=FirebaseHelper.getInstance().getCurrentUserId();
        if(uid==null){ login(); return; }
        binding=ActivityCommunityBinding.inflate(getLayoutInflater()); setContentView(binding.getRoot());
        ScreenHelper.setupEdgeToEdge(binding.headerLayout,binding.bottomNavigation);
        binding.bottomNavigation.setSelectedItemId(R.id.navigation_community);
        binding.bottomNavigation.setOnItemSelectedListener(item -> {
            int id=item.getItemId(); if(id==R.id.navigation_community)return true;
            Class<?> destino=id==R.id.navigation_inicio?MainActivity.class:id==R.id.navigation_pegada?CarbonFootprintActivity.class:GreenPointsActivity.class;
            Intent i=new Intent(this,destino); i.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP|Intent.FLAG_ACTIVITY_SINGLE_TOP); startActivity(i); finish(); return true;
        });
        List<String> categorias=new ArrayList<>(); categorias.add("Todas as categorias"); categorias.addAll(Arrays.asList(ForumRepository.CATEGORIES));
        binding.spCategory.setAdapter(new ArrayAdapter<>(this,android.R.layout.simple_spinner_dropdown_item,categorias));
        binding.spCategory.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener(){
            @Override public void onNothingSelected(AdapterView<?> p) { }
            @Override public void onItemSelected(AdapterView<?> p,View v,int pos,long id){ if(pronto)mostrar(); }
        });
        binding.etSearch.addTextChangedListener(new TextWatcher(){
            @Override public void beforeTextChanged(CharSequence s,int start,int count,int after) { }
            @Override public void onTextChanged(CharSequence s,int start,int before,int count){ if(pronto)mostrar(); }
            @Override public void afterTextChanged(Editable e) { }
        });
        binding.btnRefresh.setOnClickListener(v->carregar());
        binding.btnNew.setOnClickListener(v -> {
            if (!ativa() || ocupado) return;
            String id = UUID.randomUUID().toString();
            ForumDialog.mostrar(this, "", "", "", (titulo, texto, categoria) -> {
                if (!ativa()) return Tasks.forException(new IllegalStateException("Sessão inválida"));
                return ForumRepository.publicar(id, titulo, texto, categoria);
            }, this::carregar);
        });
    }
    private boolean ativa(){ return uid!=null&&uid.equals(FirebaseHelper.getInstance().getCurrentUserId())&&!isFinishing()&&!isDestroyed(); }
    @Override protected void onResume(){ super.onResume(); if(isFinishing())return; if(!ativa()){login();return;} carregar(); }
    private void bloquear(boolean valor){ ocupado=valor; binding.btnNew.setEnabled(!valor); binding.btnRefresh.setEnabled(!valor); }
    private void carregar(){
        if(ocupado||!ativa())return; bloquear(true); pronto=false; lista.clear(); binding.listPosts.removeAllViews();
        binding.tvStatus.setText(R.string.forum_carregar_publicacoes);
        binding.tvStatus.setVisibility(View.VISIBLE);
        ForumRepository.listar().addOnCompleteListener(t->{ if(!ativa())return; bloquear(false); if(!t.isSuccessful()){binding.tvStatus.setText("Não foi possível carregar a comunidade. Verifique a Internet e as regras do Firestore.");return;}
            lista.addAll(t.getResult().getDocuments()); pronto=true; mostrar(); });
    }
    private String campo(DocumentSnapshot d,String nome){ String s=d.getString(nome); return s==null?"":s; }
    private void mostrar(){
        binding.listPosts.removeAllViews(); String pesquisa=binding.etSearch.getText().toString().trim().toLowerCase(Locale.ROOT); String categoria=String.valueOf(binding.spCategory.getSelectedItem());
        for(DocumentSnapshot d:lista){ String titulo=campo(d,"titulo"),texto=campo(d,"texto"),cat=campo(d,"categoria");
            if(binding.spCategory.getSelectedItemPosition()>0&&!categoria.equals(cat))continue;
            if(!(titulo+" "+texto).toLowerCase(Locale.ROOT).contains(pesquisa))continue;
            ItemForumPostBinding b=ItemForumPostBinding.inflate(getLayoutInflater(),binding.listPosts,false);
            b.tvAuthor.setText(campo(d, "autorNome"));
            MedalhasUi.mostrar(b.tvMedal, d.getString("medalha"));
            b.tvTitle.setText(titulo);
            b.tvBody.setText(texto);
            b.tvCategory.setText(cat);
            b.getRoot().setOnClickListener(v->{ if(ativa()&&!ocupado){Intent i=new Intent(this,PostActivity.class);i.putExtra("postId",d.getId());startActivity(i);} }); binding.listPosts.addView(b.getRoot());
        }
        boolean vazio = binding.listPosts.getChildCount() == 0;
        binding.tvStatus.setText(R.string.forum_sem_publicacoes);
        binding.tvStatus.setVisibility(vazio ? View.VISIBLE : View.GONE);
    }
    private void login(){Intent i=new Intent(this,LoginActivity.class);i.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TASK);startActivity(i);finish();}
}
