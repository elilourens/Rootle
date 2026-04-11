import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.*;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.Executors;
import java.util.stream.Collectors;

public class Server {

    static final int PORT = 8080;
    static final int MOLECULE_ENTRY_SIZE = 224;
    static final int FLAVOR_ENTRY_SIZE   = 75;

    static ghettoDB molDB, molNusDB, flvDB, flvNusDB;
    static List<String> molIndex, nusIndex, flvIndex, flvNusIndex;
    static Map<String, List<String>> recipeMap;
    static Map<String, Double> carbonScores;
    static List<String> recipeTitles;
    static Map<String, Integer> molIndexMap; // O(1) ingredient lookup

    public static void main(String[] args) throws IOException {
        System.out.println("Loading databases...");
        molDB    = new ghettoDB("db.bin",         MOLECULE_ENTRY_SIZE);
        molNusDB = new ghettoDB("nus.bin",         MOLECULE_ENTRY_SIZE);
        flvDB    = new ghettoDB("flavor_db.bin",   FLAVOR_ENTRY_SIZE);
        flvNusDB = new ghettoDB("flavor_nus.bin",  FLAVOR_ENTRY_SIZE);

        molIndex    = Files.readAllLines(Paths.get("index.txt"));
        nusIndex    = Files.readAllLines(Paths.get("nus_index.txt"));
        flvIndex    = Files.readAllLines(Paths.get("flavor_index.txt"));
        flvNusIndex = Files.readAllLines(Paths.get("flavor_nus_index.txt"));

        carbonScores = Main.loadCarbonScores("carbon_scores.json");
        recipeMap    = Main.loadRecipeMap("recipe_map.csv");
        recipeTitles = new ArrayList<>(recipeMap.keySet());
        Collections.sort(recipeTitles);

        molIndexMap = new HashMap<>(molIndex.size() * 2);
        for (int i = 0; i < molIndex.size(); i++)
            molIndexMap.put(molIndex.get(i).toLowerCase(), i);

        HttpServer server = HttpServer.create(new InetSocketAddress(PORT), 0);
        server.createContext("/api/recipes/search",     Server::handleRecipeSearch);
        server.createContext("/api/recipe",             Server::handleRecipe);
        server.createContext("/api/ingredients/search", Server::handleIngredientSearch);
        server.createContext("/api/ingredient",         Server::handleIngredient);
        server.setExecutor(Executors.newFixedThreadPool(20));
        server.start();
        System.out.println("Server running on http://localhost:" + PORT);
    }

    // ── /api/recipes/search?q=... ─────────────────────────────────────────────

    static void handleRecipeSearch(HttpExchange ex) throws IOException {
        setCors(ex);
        if (ex.getRequestMethod().equalsIgnoreCase("OPTIONS")) { ex.sendResponseHeaders(204, -1); return; }
        try {
            String q = param(ex.getRequestURI().getQuery(), "q");
            if (q == null || q.isBlank()) { sendJson(ex, "[]"); return; }

            String lq = q.toLowerCase().trim();

            List<String> results = recipeTitles.stream()
                .filter(t -> t.toLowerCase().contains(lq))
                .sorted(Comparator
                    .comparingInt((String t) -> t.toLowerCase().startsWith(lq) ? 0 : 1)
                    .thenComparingInt(String::length))
                .limit(12)
                .collect(Collectors.toList());

            StringBuilder sb = new StringBuilder("[");
            for (int i = 0; i < results.size(); i++) {
                if (i > 0) sb.append(",");
                sb.append(js(results.get(i)));
            }
            sb.append("]");
            sendJson(ex, sb.toString());
        } catch (Exception e) {
            sendError(ex, 500, "Search failed: " + e.getMessage());
        }
    }

    // ── /api/recipe?title=... ─────────────────────────────────────────────────

    static void handleRecipe(HttpExchange ex) throws IOException {
        setCors(ex);
        if (ex.getRequestMethod().equalsIgnoreCase("OPTIONS")) { ex.sendResponseHeaders(204, -1); return; }
        try {
        String title = param(ex.getRequestURI().getQuery(), "title");
        if (title == null) { send404(ex); return; }

        String matched = Main.findRecipe(recipeMap, title);
        if (matched == null) { send404(ex); return; }

        List<String> ingredients = recipeMap.get(matched);
        StringBuilder sb = new StringBuilder();
        sb.append("{\"title\":").append(js(matched)).append(",\"ingredients\":[");

        for (int ii = 0; ii < ingredients.size(); ii++) {
            if (ii > 0) sb.append(",");
            String ing = ingredients.get(ii).trim();
            sb.append("{\"name\":").append(js(ing));

            Integer idx = molIndexMap.get(ing.toLowerCase());
            if (idx == null) {
                sb.append(",\"found\":false,\"alternatives\":[]}");
                continue;
            }

            sb.append(",\"found\":true,\"alternatives\":[");
            byte[] molVec = molDB.getEntry(idx);

            List<AltEntry> alts = new ArrayList<>();

            // NUS alternatives (top 2)
            for (int i : molNusDB.getSimilarEntries(molVec, 2)) {
                String name = nusIndex.get(i);
                alts.add(new AltEntry(
                    name,
                    molNusDB.getSharedMolecules(molVec, molNusDB.getEntry(i)),
                    carbonScores.getOrDefault(name, -1.0),
                    true
                ));
            }

            // Similar non-NUS sorted by carbon (top 5)
            int[] top6 = molDB.getSimilarEntries(molVec, 6);
            List<int[]> candidates = new ArrayList<>();
            for (int i : top6) {
                if (i == idx) continue;
                candidates.add(new int[]{i});
                if (candidates.size() == 5) break;
            }
            candidates.sort(Comparator.comparingDouble(
                c -> carbonScores.getOrDefault(molIndex.get(c[0]), Double.MAX_VALUE)
            ));
            for (int[] c : candidates) {
                String name = molIndex.get(c[0]);
                alts.add(new AltEntry(
                    name,
                    molDB.getSharedMolecules(molVec, molDB.getEntry(c[0])),
                    carbonScores.getOrDefault(name, -1.0),
                    false
                ));
            }

            for (int i = 0; i < alts.size(); i++) {
                if (i > 0) sb.append(",");
                AltEntry a = alts.get(i);
                sb.append("{\"name\":").append(js(a.name))
                  .append(",\"sharedMolecules\":").append(a.sharedMolecules)
                  .append(",\"carbon\":").append(a.carbon)
                  .append(",\"isNus\":").append(a.isNus)
                  .append("}");
            }

            sb.append("]}");
        }

        sb.append("]}");
        sendJson(ex, sb.toString());
        } catch (Exception e) {
            sendError(ex, 500, "Failed to load recipe: " + e.getMessage());
        }
    }

    // ── /api/ingredients/search?q=... ─────────────────────────────────────────

    static void handleIngredientSearch(HttpExchange ex) throws IOException {
        setCors(ex);
        if (ex.getRequestMethod().equalsIgnoreCase("OPTIONS")) { ex.sendResponseHeaders(204, -1); return; }
        try {
            String q = param(ex.getRequestURI().getQuery(), "q");
            if (q == null || q.isBlank()) { sendJson(ex, "[]"); return; }

            String lq = q.toLowerCase().trim();

            List<String> results = molIndex.stream()
                .filter(n -> n.toLowerCase().contains(lq))
                .sorted(Comparator
                    .comparingInt((String n) -> n.toLowerCase().startsWith(lq) ? 0 : 1)
                    .thenComparingInt(String::length))
                .limit(12)
                .collect(Collectors.toList());

            StringBuilder sb = new StringBuilder("[");
            for (int i = 0; i < results.size(); i++) {
                if (i > 0) sb.append(",");
                sb.append(js(results.get(i)));
            }
            sb.append("]");
            sendJson(ex, sb.toString());
        } catch (Exception e) {
            sendError(ex, 500, "Search failed: " + e.getMessage());
        }
    }

    // ── /api/ingredient?name=... ──────────────────────────────────────────────

    static void handleIngredient(HttpExchange ex) throws IOException {
        setCors(ex);
        if (ex.getRequestMethod().equalsIgnoreCase("OPTIONS")) { ex.sendResponseHeaders(204, -1); return; }
        try {
            String name = param(ex.getRequestURI().getQuery(), "name");
            if (name == null) { send404(ex); return; }

            Integer idx = molIndexMap.get(name.toLowerCase());
            if (idx == null) {
                // Return not-found payload so the UI can display a friendly message
                sendJson(ex, "{\"name\":" + js(name) + ",\"found\":false,\"alternatives\":[]}");
                return;
            }

            byte[] molVec = molDB.getEntry(idx);
            List<AltEntry> alts = new ArrayList<>();

            // NUS alternatives (top 2)
            for (int i : molNusDB.getSimilarEntries(molVec, 2)) {
                String n = nusIndex.get(i);
                alts.add(new AltEntry(
                    n,
                    molNusDB.getSharedMolecules(molVec, molNusDB.getEntry(i)),
                    carbonScores.getOrDefault(n, -1.0),
                    true
                ));
            }

            // Similar non-NUS sorted by carbon (top 5)
            int[] top6 = molDB.getSimilarEntries(molVec, 6);
            List<int[]> candidates = new ArrayList<>();
            for (int i : top6) {
                if (i == idx) continue;
                candidates.add(new int[]{i});
                if (candidates.size() == 5) break;
            }
            candidates.sort(Comparator.comparingDouble(
                c -> carbonScores.getOrDefault(molIndex.get(c[0]), Double.MAX_VALUE)
            ));
            for (int[] c : candidates) {
                String n = molIndex.get(c[0]);
                alts.add(new AltEntry(
                    n,
                    molDB.getSharedMolecules(molVec, molDB.getEntry(c[0])),
                    carbonScores.getOrDefault(n, -1.0),
                    false
                ));
            }

            StringBuilder sb = new StringBuilder();
            sb.append("{\"name\":").append(js(molIndex.get(idx)))
              .append(",\"found\":true,\"alternatives\":[");
            for (int i = 0; i < alts.size(); i++) {
                if (i > 0) sb.append(",");
                AltEntry a = alts.get(i);
                sb.append("{\"name\":").append(js(a.name))
                  .append(",\"sharedMolecules\":").append(a.sharedMolecules)
                  .append(",\"carbon\":").append(a.carbon)
                  .append(",\"isNus\":").append(a.isNus)
                  .append("}");
            }
            sb.append("]}");
            sendJson(ex, sb.toString());
        } catch (Exception e) {
            sendError(ex, 500, "Failed to load ingredient: " + e.getMessage());
        }
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    record AltEntry(String name, int sharedMolecules, double carbon, boolean isNus) {}

    static void setCors(HttpExchange ex) {
        ex.getResponseHeaders().add("Access-Control-Allow-Origin",  "*");
        ex.getResponseHeaders().add("Access-Control-Allow-Methods", "GET, OPTIONS");
        ex.getResponseHeaders().add("Access-Control-Allow-Headers", "Content-Type");
    }

    static void sendJson(HttpExchange ex, String body) throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        ex.getResponseHeaders().add("Content-Type", "application/json; charset=utf-8");
        ex.sendResponseHeaders(200, bytes.length);
        try (OutputStream os = ex.getResponseBody()) { os.write(bytes); }
    }

    static void send404(HttpExchange ex) throws IOException {
        sendError(ex, 404, "not found");
    }

    static void sendError(HttpExchange ex, int status, String message) throws IOException {
        byte[] bytes = ("{\"error\":" + js(message) + "}").getBytes(StandardCharsets.UTF_8);
        ex.getResponseHeaders().add("Content-Type", "application/json; charset=utf-8");
        ex.sendResponseHeaders(status, bytes.length);
        try (OutputStream os = ex.getResponseBody()) { os.write(bytes); }
    }

    static String param(String query, String key) {
        if (query == null) return null;
        for (String part : query.split("&")) {
            String[] kv = part.split("=", 2);
            if (kv.length == 2 && kv[0].equals(key)) {
                return URLDecoder.decode(kv[1], StandardCharsets.UTF_8);
            }
        }
        return null;
    }

    /** JSON-safe string literal */
    static String js(String s) {
        StringBuilder sb = new StringBuilder("\"");
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            switch (c) {
                case '"'  -> sb.append("\\\"");
                case '\\' -> sb.append("\\\\");
                case '\n' -> sb.append("\\n");
                case '\r' -> sb.append("\\r");
                case '\t' -> sb.append("\\t");
                case '\b' -> sb.append("\\b");
                case '\f' -> sb.append("\\f");
                default   -> {
                    if (c < 0x20) sb.append(String.format("\\u%04x", (int) c));
                    else sb.append(c);
                }
            }
        }
        return sb.append("\"").toString();
    }
}
