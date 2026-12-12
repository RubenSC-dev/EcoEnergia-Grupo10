package com.example.ecoenergia.model;

import java.util.ArrayList;
import java.util.List;
import java.util.HashMap;
import java.util.Map;
import java.text.Normalizer;
import java.util.Locale;

public class SavingTipsManager {
    private final List<SavingTip> dicas = new ArrayList<>();
    private final Map<String, String> termos = new HashMap<>();
    public SavingTipsManager() { reset(); }
    private void dica(String id, String titulo, String texto, String categoria, String filtro) {
        dicas.add(new SavingTip(id, titulo, texto, 0, categoria)); termos.put(id, filtro);
    }
    public void reset() {
        dicas.clear(); termos.clear();
        dica("d1", "Desligar luzes desnecessárias", "Desligue a iluminação de divisões vazias.", ConsumptionCategory.ILUMINACAO, "");
        dica("d2", "Ajustar o ar condicionado", "Limpe os filtros e ajuste a temperatura de forma moderada.", ConsumptionCategory.CLIMATIZACAO, "ar condicionado|ac");
        dica("d3", "Evitar o modo standby", "Desligue equipamentos informáticos quando não são utilizados.", ConsumptionCategory.INFORMATICA, "");
        dica("d4", "Utilizar lâmpadas LED", "Prefira lâmpadas eficientes quando precisar de substituir as atuais.", ConsumptionCategory.ILUMINACAO, "");
        dica("d5", "Aquecer apenas divisões ocupadas", "Feche portas e evite aquecer espaços vazios.", ConsumptionCategory.CLIMATIZACAO, "");
        dica("d6", "Ativar o modo de poupança", "Suspenda o computador e reduza o brilho quando possível.", ConsumptionCategory.INFORMATICA, "computador|portatil|pc|monitor");
        dica("d7", "Lavar roupa a baixa temperatura", "Use programas eficientes e cargas completas quando adequado.", ConsumptionCategory.ELETRODOMESTICOS, "roupa");
        dica("d8", "Usar o programa Eco", "Utilize a máquina de lavar loiça com carga completa.", ConsumptionCategory.ELETRODOMESTICOS, "loica|louca");
        dica("d9", "Manter o frigorífico fechado", "Evite aberturas prolongadas e verifique a vedação da porta.", ConsumptionCategory.ELETRODOMESTICOS, "frigorifico|congelador");
        dica("d10", "Aproveitar o calor residual", "Quando a receita permitir, desligue o forno perto do fim.", ConsumptionCategory.COZINHA, "forno");
        dica("d11", "Cozinhar com tampa", "Use uma tampa e um recipiente adequado ao tamanho da zona de aquecimento.", ConsumptionCategory.COZINHA, "");
        dica("d12", "Desligar a televisão", "Evite deixá-la ligada quando ninguém está a ver.", ConsumptionCategory.ELETRODOMESTICOS, "televisao|tv");
        dica("d13", "Reduzir o tempo de utilização", "Identifique equipamentos que podem ficar desligados quando não são necessários.", ConsumptionCategory.OUTROS, "");
        dica("d14", "Planear a utilização dos aparelhos", "Agrupe tarefas e evite ciclos incompletos quando possível.", ConsumptionCategory.ELETRODOMESTICOS, "");
        dica("d15", "Evitar perdas de calor", "Ajuste os horários de aquecimento às necessidades, sem comprometer a segurança.", ConsumptionCategory.CLIMATIZACAO, "aquecedor|termoacumulador");
    }
    private static String normalizar(String texto) {
        return Normalizer.normalize(texto == null ? "" : texto, Normalizer.Form.NFD).replaceAll("\\p{M}", "").toLowerCase(Locale.ROOT);
    }
    // Seleciona dicas relevantes para os equipamentos efetivamente utilizados.
    public List<SavingTip> personalizar(List<Consumption> consumos, double preco, java.time.YearMonth mes) {
        Map<String, Double> pesos = new HashMap<>();
        List<SavingTip> resultado = new ArrayList<>();
        for (SavingTip dica : dicas) {
            double peso = 0, consumoMes = 0;
            String filtro = termos.get(dica.getId());
            for (Consumption c : consumos) {
                String nome = normalizar(c.getNomeEquipamento());
                boolean corresponde = false;
                if (!filtro.isEmpty()) for (String termo : filtro.split("\\|")) {
                    if (termo.length() <= 2 ? java.util.Arrays.asList(nome.split("[^a-z0-9]+")).contains(termo) : nome.contains(termo)) corresponde = true;
                }
                if (filtro.isEmpty() ? dica.getCategoria().equals(c.getCategoria()) : corresponde) {
                    peso += c.getKwh();
                    java.time.LocalDate data = EnergyCalculator.parseDate(c.getDataIso());
                    if (data != null && java.time.YearMonth.from(data).equals(mes)) consumoMes += c.getKwh();
                }
            }
            if (peso > 0) {
                // Cenário ilustrativo de menos 10% de consumo, não uma promessa de poupança.
                resultado.add(new SavingTip(dica.getId(), dica.getTitulo(), dica.getDescricao(), consumoMes * preco * 0.10, dica.getCategoria()));
                pesos.put(dica.getId(), peso);
            }
        }
        resultado.sort((a,b) -> Double.compare(pesos.get(b.getId()), pesos.get(a.getId())));
        return resultado;
    }
}
