package com.example.ecoenergia.model;

import java.io.Serializable;
import java.util.Locale;
import java.util.UUID;

// Representa um registo de consumo enviado entre Activities.
public class Consumption implements Serializable {
    private String id;
    private String nomeEquipamento;
    private String categoria;
    private double kwh;
    private String dataIso; // Data do consumo: ISO (aaaa-MM-dd); aceita datas antigas dd/MM/aaaa.
    private long timestamp;
    private String equipamentoId;
    private Double potenciaW;
    private Double minutosUtilizacao;

    public String getEquipamentoId() { return equipamentoId; }
    public void setEquipamentoId(String equipamentoId) { this.equipamentoId = equipamentoId; }
    public Double getPotenciaW() { return potenciaW; }
    public void setPotenciaW(Double potenciaW) { this.potenciaW = potenciaW; }
    public Double getMinutosUtilizacao() { return minutosUtilizacao; }
    public void setMinutosUtilizacao(Double minutosUtilizacao) { this.minutosUtilizacao = minutosUtilizacao; }

    public Consumption() {
        this.id = UUID.randomUUID().toString();
        this.timestamp = System.currentTimeMillis();
    }

    public Consumption(String id, String nomeEquipamento, String categoria, double kwh, String dataIso, long timestamp) {
        this.id = id != null ? id : UUID.randomUUID().toString();
        this.nomeEquipamento = nomeEquipamento;
        this.categoria = categoria;
        this.kwh = kwh;
        this.dataIso = dataIso;
        this.timestamp = timestamp;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getNomeEquipamento() {
        return nomeEquipamento;
    }

    public void setNomeEquipamento(String nomeEquipamento) {
        this.nomeEquipamento = nomeEquipamento;
    }

    public String getCategoria() {
        return categoria;
    }

    public void setCategoria(String categoria) {
        this.categoria = categoria;
    }

    public double getKwh() {
        return kwh;
    }

    public void setKwh(double kwh) {
        this.kwh = kwh;
    }

    public String getDataIso() {
        return dataIso;
    }

    public void setDataIso(String dataIso) {
        this.dataIso = dataIso;
    }

    public long getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(long timestamp) {
        this.timestamp = timestamp;
    }

    public String getKwhFormatado() {
        return String.format(Locale.forLanguageTag("pt-PT"), "%.1f kWh", kwh);
    }
}
