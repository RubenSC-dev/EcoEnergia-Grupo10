package com.example.ecoenergia.model;

// Uma meta pertence a um mês e guarda o preço usado no orçamento.
public class Goal {
    private String mes, tipo;
    private double limite, preco;
    public Goal() { }
    public Goal(String mes, String tipo, double limite, double preco) {
        this.mes = mes; this.tipo = tipo; this.limite = limite; this.preco = preco;
    }
    public String getMes() { return mes; }
    public void setMes(String mes) { this.mes = mes; }
    public String getTipo() { return tipo; }
    public void setTipo(String tipo) { this.tipo = tipo; }
    public double getLimite() { return limite; }
    public void setLimite(double limite) { this.limite = limite; }
    public double getPreco() { return preco; }
    public void setPreco(double preco) { this.preco = preco; }
    public String id() { return mes + "_" + tipo; }
}
