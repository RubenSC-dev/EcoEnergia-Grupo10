package com.example.ecoenergia;

import android.content.Intent;
import android.content.res.ColorStateList;
import android.os.Bundle;
import android.text.InputType;
import android.text.method.DigitsKeyListener;
import android.view.View;
import android.widget.*;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.ViewCompat;
import com.example.ecoenergia.databinding.ActivityGreenPointsBinding;
import com.example.ecoenergia.databinding.DialogGoalBinding;
import com.example.ecoenergia.databinding.ItemGoalBinding;
import com.example.ecoenergia.databinding.ItemMedalBinding;
import com.example.ecoenergia.databinding.ItemSavingTipBinding;
import com.example.ecoenergia.model.*;
import com.example.ecoenergia.util.MedalhasUi;
import com.example.ecoenergia.util.ScreenHelper;
import com.google.android.gms.tasks.Tasks;
import com.google.android.gms.tasks.Task;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.QuerySnapshot;
import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.YearMonth;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.*;

public class GreenPointsActivity extends AppCompatActivity {
    private ActivityGreenPointsBinding binding;
    private final ConsumptionManager manager = ConsumptionManager.getInstance();
    private final Locale pt = Locale.forLanguageTag("pt-PT");
    private final DateTimeFormatter formatoMes = DateTimeFormatter.ofPattern("LLLL 'de' uuuu", pt);
    private final List<Goal> metas = new ArrayList<>();
    private final PointsManager pontos = new PointsManager();
    private String uid;
    private boolean ocupado, pronto;
    private boolean dicasExpandidas;
    @Override protected void onCreate(Bundle estado) {
        super.onCreate(estado);
        uid = FirebaseHelper.getInstance().getCurrentUserId();
        if (uid == null) { irParaLogin(); return; }
        binding = ActivityGreenPointsBinding.inflate(getLayoutInflater()); setContentView(binding.getRoot());
        ScreenHelper.setupEdgeToEdge(binding.headerLayout, binding.bottomNavigation);
        binding.bottomNavigation.setSelectedItemId(R.id.navigation_pontos);
        binding.bottomNavigation.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            if (id == R.id.navigation_pontos) return true;
            if (id == R.id.navigation_inicio) abrir(MainActivity.class);
            else if (id == R.id.navigation_pegada) abrir(CarbonFootprintActivity.class);
            else if (id == R.id.navigation_community) abrir(CommunityActivity.class);
            else return false;
            return true;
        });
        binding.btnGoal.setEnabled(false);
        binding.btnGoal.setOnClickListener(v -> editarMeta());
        dicasExpandidas = estado != null && estado.getBoolean("dicasExpandidas");
        atualizarVisibilidadeDicas();
        binding.btnDicas.setOnClickListener(v -> {
            dicasExpandidas = !dicasExpandidas;
            atualizarVisibilidadeDicas();
        });
    }

    @Override protected void onSaveInstanceState(Bundle estado) {
        super.onSaveInstanceState(estado);
        estado.putBoolean("dicasExpandidas", dicasExpandidas);
    }

    private void atualizarVisibilidadeDicas() {
        binding.layoutDicasContainer.setVisibility(dicasExpandidas ? View.VISIBLE : View.GONE);
        binding.btnDicas.setIconResource(dicasExpandidas ? R.drawable.ic_expand_less : R.drawable.ic_expand_more);
        ViewCompat.setStateDescription(binding.btnDicas,
                getString(dicasExpandidas ? R.string.dicas_expandidas : R.string.dicas_recolhidas));
    }
    private void abrir(Class<?> c) { Intent i = new Intent(this, c); i.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP); startActivity(i); finish(); }
    private boolean ativa() { return uid != null && uid.equals(FirebaseHelper.getInstance().getCurrentUserId()) && !isFinishing() && !isDestroyed(); }
    @Override protected void onResume() { super.onResume(); if (isFinishing()) return; if (!ativa()) { irParaLogin(); return; } carregar(); }
    private void carregar() {
        if (ocupado || !ativa()) return;
        ocupado = true; pronto = false;
        binding.tvSyncStatus.setOnClickListener(null);
        binding.tvSyncStatus.setVisibility(View.VISIBLE);
        binding.btnGoal.setEnabled(false);
        binding.tvSyncStatus.setText("A consultar o Firestore…");
        manager.carregarDados(ok -> {
            if (!ativa()) return;
            if (!ok) { falhou(); return; }
            Task<QuerySnapshot> tMetas = RewardsRepository.lerMetas(uid);
            Task<QuerySnapshot> tConquistas = RewardsRepository.lerConquistas(uid);
            Task<DocumentSnapshot> tPerfil = FirestoreData.lerPerfil(uid);
            Tasks.whenAll(tMetas,tConquistas,tPerfil).addOnCompleteListener(t -> {
                if (!ativa()) return;
                if (!t.isSuccessful()) { falhou(); return; }
                try {
                    metas.clear();
                    for (DocumentSnapshot d : tMetas.getResult().getDocuments()) {
                        Goal g = d.toObject(Goal.class);
                        if (g == null) continue;
                        // Mantém no histórico as metas de 100% criadas por versões anteriores.
                        boolean reducaoTotal = "reducao".equals(g.getTipo()) && g.getLimite() == 100;
                        if (GoalCalculator.valido(g.getTipo(), g.getLimite()) || reducaoTotal) {
                            YearMonth.parse(g.getMes());
                            metas.add(g);
                        }
                    }
                    Set<String> ids = new HashSet<>();
                    for (DocumentSnapshot d : tConquistas.getResult().getDocuments()) ids.add(d.getId());
                    Long total = tPerfil.getResult().getLong("pontosVerdes");
                    pontos.carregar(total == null ? 0 : total.intValue(), ids);
                    ocupado = false; pronto = true; binding.btnGoal.setEnabled(true);
                    binding.tvSyncStatus.setVisibility(View.GONE);
                    renderizar();
                } catch (RuntimeException e) { falhou(); }
            });
        });
    }
    private void falhou() {
        ocupado = false; pronto = false; binding.btnGoal.setEnabled(false);
        binding.layoutDicasContainer.removeAllViews(); binding.listGoals.removeAllViews();
        binding.tvSemMetas.setVisibility(View.GONE);
        binding.btnDicas.setText(R.string.title_dicas);
        binding.tvPontosTotais.setText("—"); binding.tvMetaPontos.setText("—"); binding.pbPontos.setProgress(0);
        binding.medalSection.setVisibility(View.GONE);
        binding.tvNotaRecompensa.setText("Dados indisponíveis");
        binding.tvSyncStatus.setVisibility(View.VISIBLE);
        binding.tvSyncStatus.setText("Não foi possível carregar os dados. Toque aqui para tentar novamente.");
        binding.tvSyncStatus.setOnClickListener(v -> carregar());
    }
    private TextView texto(String valor) { TextView t = new TextView(this); t.setText(valor); t.setTextColor(getColor(R.color.text_dark)); t.setTextSize(15); t.setPadding(0,12,0,8); return t; }
    private void renderizar() {
        binding.layoutDicasContainer.removeAllViews();
        List<Consumption> lista = manager.getConsumos();
        mostrarMetas(lista);
        List<SavingTip> dicas = manager.getSavingTipsManager().personalizar(lista,manager.getPrecoKwh(),YearMonth.now());
        binding.btnDicas.setText(getString(R.string.dicas_com_contagem, getString(R.string.title_dicas), dicas.size()));
        if (dicas.isEmpty()) binding.layoutDicasContainer.addView(texto("Registe consumos para receber dicas relacionadas com os seus equipamentos."));
        for (SavingTip dica : dicas) {
            ItemSavingTipBinding linha = ItemSavingTipBinding.inflate(getLayoutInflater(),binding.layoutDicasContainer,false);
            View item = linha.getRoot();
            linha.imgDicaIcon.setImageResource(ConsumptionCategory.getIconResId(dica.getCategoria()));
            linha.tvDicaTitulo.setText(dica.getTitulo());
            String id = "tip_"+dica.getId();
            linha.tvDicaPoupanca.setText(dica.getDescricao()+(dica.getPoupancaEstimadaEuros()>0?String.format(pt,"\nSe reduzir 10%% deste consumo: cerca de %.2f € (cenário ilustrativo).",dica.getPoupancaEstimadaEuros()):"")+"\n"+(pontos.concluido(id)?"Concluída":"Confirmar aplicação · +25 pontos"));
            item.setOnClickListener(v -> { if (!pontos.concluido(id) && pronto && !ocupado) new AlertDialog.Builder(this).setTitle("Aplicou esta dica?").setMessage("A conclusão é uma confirmação sua, não uma medição de poupança.").setNegativeButton("Cancelar",null).setPositiveButton("Confirmar",(d,w)->premiar(id,25)).show(); });
            binding.layoutDicasContainer.addView(item);
        }
        int total = pontos.getPontosVerdes(), meta = pontos.getMetaPontos();
        binding.tvPontosTotais.setText(total+" pontos"); binding.tvMetaPontos.setText(PointsManager.medalha(total));
        binding.pbPontos.setMax(meta); binding.pbPontos.setProgress(Math.min(total,meta));
        binding.tvNotaRecompensa.setText(total>=1000?"Todas as medalhas desbloqueadas!":"Faltam "+(meta-total)+" pontos para a próxima medalha.");
        mostrarMedalhas(total);
    }

    private void mostrarMetas(List<Consumption> consumos) {
        binding.listGoals.removeAllViews();
        binding.tvSemMetas.setVisibility(metas.isEmpty() ? View.VISIBLE : View.GONE);
        metas.sort(Comparator.comparing(Goal::getMes).reversed());
        YearMonth mesAtual = YearMonth.now(ZoneOffset.UTC);
        for (Goal meta : metas) mostrarMeta(meta, consumos, mesAtual);
    }

    private void mostrarMeta(Goal meta, List<Consumption> consumos, YearMonth mesAtual) {
        ItemGoalBinding card = ItemGoalBinding.inflate(getLayoutInflater(), binding.listGoals, false);
        binding.listGoals.addView(card.getRoot());
        YearMonth mes = YearMonth.parse(meta.getMes());
        String id = "goal_" + meta.id();
        boolean recebida = pontos.concluido(id);
        boolean orcamento = "euros".equals(meta.getTipo());
        boolean reducao = "reducao".equals(meta.getTipo());
        card.tvMesMeta.setText(mes.format(formatoMes));
        if (orcamento) {
            card.tvNomeMeta.setText(R.string.goals_tipo_orcamento);
            card.imgMeta.setImageResource(R.drawable.ic_euro);
            card.lblRegistado.setText(R.string.goals_custo);
        } else if (reducao) {
            card.tvNomeMeta.setText(R.string.goals_tipo_reducao);
            card.imgMeta.setImageResource(R.drawable.ic_leaf);
            card.tvDetalheMeta.setText(getString(R.string.goals_reduzir, decimalExato(meta.getLimite())));
            card.tvDetalheMeta.setVisibility(View.VISIBLE);
        } else {
            card.tvNomeMeta.setText(R.string.goals_tipo_consumo);
            card.imgMeta.setImageResource(R.drawable.ic_bolt);
        }

        if (!GoalCalculator.valido(meta.getTipo(), meta.getLimite())) {
            card.valoresMeta.setVisibility(View.GONE);
            int estado = mes.equals(mesAtual) ? R.string.goals_editar_reducao : R.string.goals_meta_invalida;
            card.tvEstadoMeta.setText(recebida ? R.string.goals_recebida : estado);
            if (!recebida) card.tvEstadoMeta.setTextColor(getColor(R.color.goal_atencao));
            return;
        }

        double limite = GoalCalculator.limite(meta, consumos);
        double usado = GoalCalculator.utilizado(meta, consumos);
        boolean temLimite = Double.isFinite(limite);
        boolean acima = temLimite && usado > limite + 4 * Math.ulp(limite);
        card.tvRegistado.setText(formatarValorMeta(usado, orcamento));
        card.tvLimite.setText(temLimite ? formatarValorMeta(limite, orcamento)
                : getString(R.string.goals_valor_indisponivel));
        if (temLimite && limite > 0) {
            card.pbLimite.setVisibility(View.VISIBLE);
            card.pbLimite.setProgress((int) Math.min(100, usado / limite * 100));
            if (acima) card.pbLimite.setProgressTintList(ColorStateList.valueOf(getColor(R.color.goal_atencao)));
        }

        if (recebida) {
            card.tvEstadoMeta.setText(R.string.goals_recebida);
        } else if (GoalCalculator.cumprida(meta, consumos, mesAtual)) {
            card.tvEstadoMeta.setText(R.string.goals_cumprida);
            card.btnRecompensa.setVisibility(View.VISIBLE);
            card.btnRecompensa.setOnClickListener(v -> premiar(id, PointsManager.PONTOS_POR_META));
        } else if (!temLimite) {
            card.tvEstadoMeta.setText(R.string.goals_sem_referencia);
        } else if (EnergyCalculator.calcularConsumo(consumos, mes) <= 0) {
            card.tvEstadoMeta.setText(R.string.goals_sem_registos);
        } else if (mes.isBefore(mesAtual) || acima) {
            card.tvEstadoMeta.setText(mes.isBefore(mesAtual) ? R.string.goals_nao_cumprida : R.string.goals_acima_limite);
            card.tvEstadoMeta.setTextColor(getColor(R.color.goal_atencao));
        } else {
            card.tvEstadoMeta.setText(R.string.goals_em_curso);
        }
    }

    private String formatarValorMeta(double valor, boolean orcamento) {
        NumberFormat formato = NumberFormat.getNumberInstance(pt);
        formato.setMaximumFractionDigits(2);
        formato.setMinimumFractionDigits(orcamento ? 2 : 0);
        boolean muitoPequeno = valor > 0 && valor < 0.01;
        String montante = formato.format(muitoPequeno ? 0.01 : valor);
        String comUnidade = getString(orcamento ? R.string.unit_euro : R.string.unit_kwh, montante);
        return muitoPequeno ? getString(R.string.goals_valor_pequeno, comUnidade) : comUnidade;
    }

    private String decimalExato(double numero) {
        return BigDecimal.valueOf(numero).stripTrailingZeros().toPlainString().replace('.', ',');
    }

    private void mostrarMedalhas(int total) {
        binding.listMedals.removeAllViews();
        for (int i = 0; i < PointsManager.LIMITES.length; i++) {
            int limite = PointsManager.LIMITES[i];
            boolean desbloqueada = total >= limite;
            ItemMedalBinding linha = ItemMedalBinding.inflate(getLayoutInflater(), binding.listMedals, false);
            linha.imgMedal.setImageResource(MedalhasUi.icone(i));
            linha.imgMedal.setAlpha(desbloqueada ? 1f : 0.6f);
            linha.tvMedalName.setText(PointsManager.MEDALHAS[i]);
            String estado = getString(desbloqueada ? R.string.medalha_desbloqueada : R.string.medalha_bloqueada);
            linha.tvMedalProgress.setText(getString(R.string.medalha_progresso,
                    getString(R.string.unit_pontos, limite), estado));
            binding.listMedals.addView(linha.getRoot());
        }
        binding.medalSection.setVisibility(View.VISIBLE);
    }
    private void premiar(String id,int valor) {
        if (!pronto || ocupado || !ativa() || pontos.concluido(id)) return;
        ocupado = true; binding.btnGoal.setEnabled(false);
        RewardsRepository.atribuir(uid,id,valor).addOnCompleteListener(t -> {
            if (!ativa()) return;
            ocupado = false;
            if (t.isSuccessful()) { Toast.makeText(this,Boolean.TRUE.equals(t.getResult())?"Ganhou "+valor+" pontos!":"Recompensa já recebida.",Toast.LENGTH_SHORT).show(); carregar(); }
            else { binding.btnGoal.setEnabled(true); Toast.makeText(this,"Não foi possível guardar a recompensa.",Toast.LENGTH_LONG).show(); }
        });
    }
    private void editarMeta() {
        if (!pronto || ocupado || !ativa()) return;
        new AlertDialog.Builder(this).setTitle(R.string.goals_escolher_tipo)
                .setItems(GoalCalculator.NOMES, (d, pos) -> mostrarFormularioMeta(pos)).show();
    }

    private void mostrarFormularioMeta(int pos) {
        YearMonth mes = YearMonth.now(ZoneOffset.UTC);
        String tipo = GoalCalculator.TIPOS[pos];
        boolean reducao = "reducao".equals(tipo);
        boolean orcamento = "euros".equals(tipo);
        DialogGoalBinding form = DialogGoalBinding.inflate(getLayoutInflater());
        form.tvMes.setText(getString(R.string.goals_editar_mes, mes.format(formatoMes)));
        form.inputMeta.setHint(getString(reducao ? R.string.goals_editar_percentagem : R.string.goals_limite));
        form.inputMeta.setSuffixText(getString(reducao ? R.string.goals_unidade_percentagem
                : orcamento ? R.string.goals_unidade_euro : R.string.goals_unidade_kwh));
        form.etMeta.setKeyListener(DigitsKeyListener.getInstance("0123456789,."));
        form.etMeta.setRawInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        for (Goal meta : metas) {
            if (meta.getMes().equals(mes.toString()) && meta.getTipo().equals(tipo)) {
                form.etMeta.setText(decimalExato(meta.getLimite()));
                break;
            }
        }
        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle(GoalCalculator.NOMES[pos])
                .setView(form.getRoot())
                .setNegativeButton(R.string.goals_cancelar, null)
                .setPositiveButton(R.string.goals_guardar, null)
                .create();
        dialog.show();
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            if (!ativa() || ocupado) return;
            double limite;
            try {
                limite = Double.parseDouble(form.etMeta.getText().toString().trim().replace(',', '.'));
            } catch (NumberFormatException e) {
                form.inputMeta.setError(getString(R.string.msg_valor_invalido));
                return;
            }
            if (!GoalCalculator.valido(tipo, limite)) {
                form.inputMeta.setError(getString(reducao ? R.string.goals_erro_reducao : R.string.goals_erro_limite));
                return;
            }
            if (!mes.equals(YearMonth.now(ZoneOffset.UTC))) {
                dialog.dismiss();
                carregar();
                return;
            }
            ocupado = true;
            dialog.dismiss();
            binding.btnGoal.setEnabled(false);
            RewardsRepository.guardarMeta(uid, new Goal(mes.toString(), tipo, limite, manager.getPrecoKwh()))
                    .addOnCompleteListener(t -> {
                        if (!ativa()) return;
                        ocupado = false;
                        if (t.isSuccessful()) carregar();
                        else {
                            binding.btnGoal.setEnabled(true);
                            Toast.makeText(this, R.string.goals_erro_guardar, Toast.LENGTH_LONG).show();
                        }
                    });
        });
    }
    private void irParaLogin() { Intent i = new Intent(this,LoginActivity.class); i.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TASK); startActivity(i); finish(); }
}
