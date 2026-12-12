package com.example.ecoenergia.model;

public class SavingTip {
    private String id;
    private String titulo;
    private String descricao;
    private double poupancaEstimadaEuros;
    private String categoria;

    public SavingTip(String id, String titulo, String descricao, double poupancaEstimadaEuros, String categoria) {
        this.id = id;
        this.titulo = titulo;
        this.descricao = descricao;
        this.poupancaEstimadaEuros = poupancaEstimadaEuros;
        this.categoria = categoria;
    }

    public String getId() {
        return id;
    }

    public String getTitulo() {
        return titulo;
    }

    public String getDescricao() {
        return descricao;
    }

    public double getPoupancaEstimadaEuros() {
        return poupancaEstimadaEuros;
    }

    public String getCategoria() {
        return categoria;
    }
}
