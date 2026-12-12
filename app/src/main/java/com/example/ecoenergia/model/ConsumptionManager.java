package com.example.ecoenergia.model;

import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import com.google.android.gms.tasks.Task;
import com.google.android.gms.tasks.Tasks;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.QuerySnapshot;

// Mantém uma cópia dos consumos do Firestore para os cálculos e ecrãs.
public class ConsumptionManager {
    private static ConsumptionManager instance;
    private String currentUserId;
    private int refreshVersion;

    public interface OnLoaded { void done(boolean sucesso); }

    // Atualiza a lista e as preferências sem misturar dados de contas diferentes.
    public void carregarDados(OnLoaded callback) {
        String uid = FirebaseHelper.getInstance().getCurrentUserId();
        resetForUser(uid);
        if (uid == null) { callback.done(false); return; }
        int version = ++refreshVersion;
        Task<QuerySnapshot> consumos = FirestoreData.lerConsumos(uid);
        Task<DocumentSnapshot> perfil = FirestoreData.lerPerfil(uid);
        Tasks.whenAll(consumos, perfil).addOnCompleteListener(t -> {
            if (!uid.equals(currentUserId) || !uid.equals(FirebaseHelper.getInstance().getCurrentUserId())) return;
            if (version != refreshVersion) { callback.done(false); return; }
            if (!t.isSuccessful()) { callback.done(false); return; }
            try {
                List<Consumption> novos = new ArrayList<>();
                for (DocumentSnapshot doc : consumos.getResult().getDocuments()) {
                    Consumption c = doc.toObject(Consumption.class);
                    if (c == null || !Double.isFinite(c.getKwh()) || c.getKwh() <= 0
                            || EnergyCalculator.parseDate(c.getDataIso()) == null) continue;
                    c.setId(doc.getId());
                    novos.add(c);
                }
                User user = perfil.getResult().toObject(User.class);
                if (user == null) { callback.done(false); return; }
                listaConsumos.clear();
                listaConsumos.addAll(novos);
                if (Double.isFinite(user.getPrecoKwh()) && user.getPrecoKwh() >= 0) precoKwh = user.getPrecoKwh();
                if (Double.isFinite(user.getFatorEmissaoCo2()) && user.getFatorEmissaoCo2() >= 0) fatorEmissaoCo2 = user.getFatorEmissaoCo2();
                callback.done(true);
            } catch (RuntimeException e) { callback.done(false); }
        });
    }
    private final List<Consumption> listaConsumos = new ArrayList<>();
    private final SavingTipsManager savingTipsManager = new SavingTipsManager();
    private double precoKwh = EnergyCalculator.DEFAULT_PRICE_KWH;
    private double fatorEmissaoCo2 = CarbonCalculator.DEFAULT_EMISSION_FACTOR;

    private ConsumptionManager() { }

    // Uma única instância partilhada pelos vários ecrãs.
    public static synchronized ConsumptionManager getInstance() {
        if (instance == null) instance = new ConsumptionManager();
        return instance;
    }

    // Limpa os dados locais quando muda a conta ou termina a sessão.
    public void resetForUser(String userId) {
        if (!Objects.equals(userId, currentUserId)) {
            clearSession();
            currentUserId = userId;
        }
    }

    public void clearSession() {
        refreshVersion++;
        currentUserId = null;
        listaConsumos.clear();
        savingTipsManager.reset();
        precoKwh = EnergyCalculator.DEFAULT_PRICE_KWH;
        fatorEmissaoCo2 = CarbonCalculator.DEFAULT_EMISSION_FACTOR;
    }

    public List<Consumption> getConsumos() {
        return new ArrayList<>(listaConsumos);
    }

    // Os cálculos ficam em classes próprias, separadas da gestão dos registos.
    public double getTotalKwhMes() {
        return EnergyCalculator.calcularConsumo(listaConsumos, YearMonth.now());
    }

    public double getCustoEstimadoMes() {
        return EnergyCalculator.calcularCusto(getTotalKwhMes(), precoKwh);
    }

    public double getEmissoesCo2Kg() {
        return CarbonCalculator.calcularEmissoes(getTotalKwhMes(), fatorEmissaoCo2);
    }

    public int getEquivalenteKmCarro() {
        return CarbonCalculator.calcularKmCarro(getEmissoesCo2Kg());
    }

    public Map<String, Double> getPercentagemPorCategoria() {
        return EnergyCalculator.calcularPercentagens(listaConsumos, YearMonth.now());
    }

    public float[] getHistoricoConsumoMensal() {
        return EnergyCalculator.calcularHistorico(listaConsumos, YearMonth.now());
    }

    public float[] getHistoricoEmissoesMensal() {
        return CarbonCalculator.calcularHistorico(getHistoricoConsumoMensal(), fatorEmissaoCo2);
    }

    public String[] getMesesHistorico() {
        return EnergyCalculator.getMesesHistorico(YearMonth.now());
    }

    public double getPrecoKwh() { return precoKwh; }
    public void setPrecoKwh(double precoKwh) { this.precoKwh = precoKwh; }
    public double getFatorEmissaoCo2() { return fatorEmissaoCo2; }
    public void setFatorEmissaoCo2(double fatorEmissaoCo2) { this.fatorEmissaoCo2 = fatorEmissaoCo2; }
    public SavingTipsManager getSavingTipsManager() { return savingTipsManager; }
}
