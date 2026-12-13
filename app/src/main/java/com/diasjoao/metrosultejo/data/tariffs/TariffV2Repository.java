package com.diasjoao.metrosultejo.data.tariffs;

import android.content.Context;

import com.diasjoao.metrosultejo.data.tariffs.model.TariffCategory;
import com.diasjoao.metrosultejo.data.tariffs.model.TariffV2;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

public final class TariffV2Repository {

    private TariffV2Repository() {
    }

    public static List<TariffV2> load(Context context) throws IOException {
        try (InputStream inputStream = context.getAssets().open("tariffs.json")) {
            try (InputStreamReader reader = new InputStreamReader(inputStream, StandardCharsets.UTF_8)) {
                return parse(JsonParser.parseReader(reader).getAsJsonObject());
            }
        }
    }

    private static List<TariffV2> parse(JsonObject root) {
        List<TariffV2> tariffs = new ArrayList<>();
        JsonArray entries = root.getAsJsonArray("tarifarios");

        for (int i = 0; i < entries.size(); i++) {
            JsonObject entry = entries.get(i).getAsJsonObject();
            String title = getOptionalString(entry, "title");
            String price = getOptionalString(entry, "price");

            tariffs.add(new TariffV2(
                    title,
                    price,
                    getOptionalString(entry, "descrição"),
                    getOptionalString(entry, "definição"),
                    getOptionalString(entry, "validade"),
                    getOptionalString(entry, "aquisição"),
                    getOptionalString(entry, "suporte"),
                    categorize(title),
                    i
            ));
        }

        return tariffs;
    }

    public static TariffCategory categorize(String title) {
        if (title == null) {
            return TariffCategory.BILHETES;
        }

        String normalized = title.trim();
        if (normalized.startsWith("Navegante") || normalized.startsWith("Antigo Combatente")) {
            return TariffCategory.NAVEGANTE;
        }
        if (normalized.startsWith("Complemento")) {
            return TariffCategory.COMPLEMENTOS;
        }
        if (normalized.startsWith("Passe")) {
            return TariffCategory.PASSES;
        }
        return TariffCategory.BILHETES;
    }

    private static String getOptionalString(JsonObject object, String key) {
        JsonElement value = object.get(key);
        return value != null && !value.isJsonNull() ? value.getAsString() : null;
    }
}
