package com.example.ecoenergia.model;

import java.util.UUID;

// Equipamento guardado para reutilizar em vários registos de consumo.
public class Equipment {
    private String id;
    private String nome;
    private String categoria;
    private double potenciaW;

    public Equipment() { }

    public Equipment(String id, String nome, String categoria, double potenciaW) {
        this.id = id == null ? UUID.randomUUID().toString() : id;
        this.nome = nome;
        this.categoria = categoria;
        this.potenciaW = potenciaW;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getNome() { return nome; }
    public void setNome(String nome) { this.nome = nome; }
    public String getCategoria() { return categoria; }
    public void setCategoria(String categoria) { this.categoria = categoria; }
    public double getPotenciaW() { return potenciaW; }
    public void setPotenciaW(double potenciaW) { this.potenciaW = potenciaW; }
}
