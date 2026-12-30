package com.example.mininghelper;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

/** Live Bazaar prices from Hypixel's public API (no key needed). Refreshed every 5 minutes. */
public final class Prices {
    private static final String BAZAAR = "https://api.hypixel.net/v2/skyblock/bazaar";
    private static final String ITEMS = "https://api.hypixel.net/v2/resources/skyblock/items";

    private static volatile Map<String, double[]> prices = Map.of(); // id -> {instasell, sellOffer}
    private static volatile Map<String, String> nameToId = Map.of();
    private static volatile Map<String, String[]> info = Map.of();   // id -> {name, tier}
    private static volatile long lastFetch;
    private static volatile boolean fetching;
    private static volatile String lastStatus = "not fetched yet";

    public static String debug() {
        return "prices: " + prices.size() + " bazaar items, " + nameToId.size() + " names, " + lastStatus;
    }

    public static boolean ready() { return !prices.isEmpty(); }

    public static double price(String id, boolean instasell) {
        double[] p = prices.get(id);
        if (p == null) return 0;
        return instasell ? p[0] : p[1];
    }

    public static boolean isBazaarItem(String id) { return prices.containsKey(id); }

    public static String idForName(String name) {
        return nameToId.get(name.replaceAll("\u00a7.", "").toLowerCase(Locale.ROOT).trim());
    }

    public static String displayName(String id) {
        String[] i = info.get(id);
        if (i != null) return i[0];
        StringBuilder sb = new StringBuilder();
        for (String w : id.toLowerCase(Locale.ROOT).split("_")) {
            if (w.isEmpty()) continue;
            if (sb.length() > 0) sb.append(' ');
            sb.append(Character.toUpperCase(w.charAt(0))).append(w.substring(1));
        }
        return sb.toString();
    }

    /** Rarity colour code for an item id. */
    public static String tierColor(String id) {
        String[] i = info.get(id);
        String tier = i == null ? "COMMON" : i[1];
        return switch (tier) {
            case "UNCOMMON" -> "\u00a7a";
            case "RARE" -> "\u00a79";
            case "EPIC" -> "\u00a75";
            case "LEGENDARY" -> "\u00a76";
            case "MYTHIC" -> "\u00a7d";
            case "DIVINE" -> "\u00a7b";
            case "SPECIAL", "VERY_SPECIAL" -> "\u00a7c";
            default -> "\u00a7f";
        };
    }

    public static void maybeRefresh() {
        long now = System.currentTimeMillis();
        if (fetching || now - lastFetch < 300_000) return;
        fetching = true;
        lastFetch = now;
        HttpClient c = HttpClient.newHttpClient();
        c.sendAsync(req(BAZAAR), HttpResponse.BodyHandlers.ofString())
                .thenAccept(r -> { lastStatus = "bazaar HTTP " + r.statusCode(); if (r.statusCode() == 200) parseBazaar(r.body()); })
                .thenCompose(v -> {
                    if (!nameToId.isEmpty() || prices.isEmpty()) return CompletableFuture.<Void>completedFuture(null);
                    return c.sendAsync(req(ITEMS), HttpResponse.BodyHandlers.ofString())
                            .thenAccept(r -> { if (r.statusCode() == 200) parseItems(r.body()); });
                })
                .whenComplete((v, t) -> { fetching = false; if (t != null) lastStatus = "error: " + t; });
    }

    private static HttpRequest req(String url) {
        return HttpRequest.newBuilder(URI.create(url))
                .timeout(Duration.ofSeconds(25))
                .header("User-Agent", "MiningHelper/1.0")
                .GET().build();
    }

    private static void parseBazaar(String body) {
        try {
            JsonObject products = JsonParser.parseString(body).getAsJsonObject().getAsJsonObject("products");
            Map<String, double[]> m = new HashMap<>();
            for (Map.Entry<String, JsonElement> e : products.entrySet()) {
                JsonObject qs = e.getValue().getAsJsonObject().getAsJsonObject("quick_status");
                if (qs == null) continue;
                double sell = qs.get("sellPrice").getAsDouble(); // instasell
                double buy = qs.get("buyPrice").getAsDouble();   // lowest sell offers
                m.put(e.getKey(), new double[]{sell, Math.max(0, buy - 0.1)});
            }
            prices = m;
        } catch (Exception ignored) { }
    }

    private static void parseItems(String body) {
        try {
            JsonArray arr = JsonParser.parseString(body).getAsJsonObject().getAsJsonArray("items");
            Map<String, String> names = new HashMap<>();
            Map<String, String[]> inf = new HashMap<>();
            for (JsonElement el : arr) {
                JsonObject o = el.getAsJsonObject();
                if (!o.has("id") || !o.has("name")) continue;
                String id = o.get("id").getAsString();
                if (!prices.containsKey(id)) continue;
                String name = o.get("name").getAsString().replaceAll("\u00a7.", "").trim();
                String tier = o.has("tier") ? o.get("tier").getAsString() : "COMMON";
                names.putIfAbsent(name.toLowerCase(Locale.ROOT), id);
                inf.put(id, new String[]{name, tier});
            }
            info = inf;
            nameToId = names;
        } catch (Exception ignored) { }
    }

    private Prices() { }
}
