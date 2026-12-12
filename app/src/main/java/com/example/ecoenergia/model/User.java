package com.example.ecoenergia.model;

import java.io.Serializable;
import java.util.HashMap;
import java.util.Map;

public class User implements Serializable {
    private String uid;
    private String nome;
    private String email;
    private long dataCriacao;
    private int pontosVerdes;
    private double precoKwh;
    private double fatorEmissaoCo2;

    public User() {
        // Construtor vazio necessário para o Firestore
        this.pontosVerdes = 0;
        this.precoKwh = EnergyCalculator.DEFAULT_PRICE_KWH;
        this.fatorEmissaoCo2 = CarbonCalculator.DEFAULT_EMISSION_FACTOR;
    }

    public User(String uid, String nome, String email, long dataCriacao) {
        this.uid = uid;
        this.nome = nome;
        this.email = email;
        this.dataCriacao = dataCriacao;
        this.pontosVerdes = 0;
        this.precoKwh = EnergyCalculator.DEFAULT_PRICE_KWH;
        this.fatorEmissaoCo2 = CarbonCalculator.DEFAULT_EMISSION_FACTOR;
    }

    public String getUid() {
        return uid;
    }

    public void setUid(String uid) {
        this.uid = uid;
    }

    public String getNome() {
        return nome;
    }

    public void setNome(String nome) {
        this.nome = nome;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public long getDataCriacao() {
        return dataCriacao;
    }

    public void setDataCriacao(long dataCriacao) {
        this.dataCriacao = dataCriacao;
    }

    public int getPontosVerdes() {
        return pontosVerdes;
    }

    public void setPontosVerdes(int pontosVerdes) {
        this.pontosVerdes = pontosVerdes;
    }

    public double getPrecoKwh() {
        return precoKwh;
    }

    public void setPrecoKwh(double precoKwh) {
        this.precoKwh = precoKwh;
    }

    public double getFatorEmissaoCo2() {
        return fatorEmissaoCo2;
    }

    public void setFatorEmissaoCo2(double fatorEmissaoCo2) {
        this.fatorEmissaoCo2 = fatorEmissaoCo2;
    }

    // Mantém os nomes dos campos já utilizados na base de dados.
    public Map<String, Object> toMap() {
        Map<String, Object> map = new HashMap<>();
        map.put("uid", uid);
        map.put("nome", nome);
        map.put("email", email);
        map.put("dataCriacao", dataCriacao);
        map.put("pontosVerdes", pontosVerdes);
        map.put("precoKwh", precoKwh);
        map.put("fatorEmissaoCo2", fatorEmissaoCo2);
        return map;
    }
}
