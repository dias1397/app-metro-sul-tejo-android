package com.diasjoao.metrosultejo.data.tariffs.model;

public class TariffV2 {

    private final String title;
    private final String price;
    private final String description;
    private final String definition;
    private final String validity;
    private final String acquisition;
    private final String support;
    private final TariffCategory category;
    private final int sourceIndex;

    public TariffV2(String title, String price, String description, String definition,
                    String validity, String acquisition, String support,
                    TariffCategory category, int sourceIndex) {
        this.title = title;
        this.price = price;
        this.description = description;
        this.definition = definition;
        this.validity = validity;
        this.acquisition = acquisition;
        this.support = support;
        this.category = category;
        this.sourceIndex = sourceIndex;
    }

    public String getTitle() {
        return title;
    }

    public String getPrice() {
        return price;
    }

    public String getDescription() {
        return description;
    }

    public String getDefinition() {
        return definition;
    }

    public String getValidity() {
        return validity;
    }

    public String getAcquisition() {
        return acquisition;
    }

    public String getSupport() {
        return support;
    }

    public TariffCategory getCategory() {
        return category;
    }

    public int getSourceIndex() {
        return sourceIndex;
    }

    public boolean isFree() {
        return price != null && price.trim().equalsIgnoreCase("gratuito");
    }
}
