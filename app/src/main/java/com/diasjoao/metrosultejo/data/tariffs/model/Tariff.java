package com.diasjoao.metrosultejo.data.tariffs.model;

public record Tariff(String title, String price, String description, String definition,
                     String validity, String acquisition, String support, TariffCategory category,
                     int sourceIndex) {

    public boolean isFree() {
        return price != null && price.trim().equalsIgnoreCase("gratuito");
    }
}
