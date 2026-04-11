import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class Main {

    static final int MOLECULE_ENTRY_SIZE = 224;
    static final int FLAVOR_ENTRY_SIZE   = 75;

    public static void main(String[] args) throws IOException {
        if (args.length == 0) {
            System.out.println("Usage:");
            System.out.println("  java Main <ingredient name>");
            System.out.println("  java Main -r <recipe name>");
            return;
        }

        ghettoDB molDB    = new ghettoDB("db.bin",         MOLECULE_ENTRY_SIZE);
        ghettoDB molNusDB = new ghettoDB("nus.bin",        MOLECULE_ENTRY_SIZE);
        ghettoDB flvDB    = new ghettoDB("flavor_db.bin",  FLAVOR_ENTRY_SIZE);
        ghettoDB flvNusDB = new ghettoDB("flavor_nus.bin", FLAVOR_ENTRY_SIZE);

        List<String> molIndex    = Files.readAllLines(Paths.get("index.txt"));
        List<String> nusIndex    = Files.readAllLines(Paths.get("nus_index.txt"));
        List<String> flvIndex    = Files.readAllLines(Paths.get("flavor_index.txt"));
        List<String> flvNusIndex = Files.readAllLines(Paths.get("flavor_nus_index.txt"));

        Map<String, Double> carbonScores = loadCarbonScores("carbon_scores.json");

        if (args[0].equals("-r")) {
            // Recipe mode
            String recipeName = String.join(" ", Arrays.copyOfRange(args, 1, args.length));
            Map<String, List<String>> recipeMap = loadRecipeMap("recipe_map.csv");

            String matchedTitle = findRecipe(recipeMap, recipeName);
            if (matchedTitle == null) {
                System.out.println("Recipe not found: " + recipeName);
                System.out.println("Recipes containing that term:");
                recipeMap.keySet().stream()
                    .filter(t -> t.toLowerCase().contains(recipeName.toLowerCase()))
                    .limit(10)
                    .forEach(t -> System.out.println("  - " + t));
                return;
            }

            List<String> ingredients = recipeMap.get(matchedTitle);
            System.out.println("Recipe: " + matchedTitle);
            System.out.println("Ingredients: " + String.join(", ", ingredients));

            for (String ingredient : ingredients) {
                int idx = findIndex(molIndex, ingredient);
                if (idx == -1) {
                    System.out.println("\n--- " + ingredient + " ---");
                    System.out.println("  (not found in database)");
                    continue;
                }

                byte[] molVec = molDB.getEntry(idx);

                System.out.println("\n--- " + ingredient + " ---");

                // Top 2 NUS by molecule similarity
                System.out.println("  NUS alternatives:");
                for (int i : molNusDB.getSimilarEntries(molVec, 2)) {
                    String name = nusIndex.get(i);
                    double carbon = carbonScores.getOrDefault(name, -1.0);
                    System.out.printf("    * %s  [shared molecules: %d | %.2f kgCO2eq/kg]%n",
                        name, molNusDB.getSharedMolecules(molVec, molNusDB.getEntry(i)), carbon);
                }

                // Top 5 similar non-NUS sorted by carbon
                System.out.println("  Similar ingredients (lowest carbon first):");
                int[] top6 = molDB.getSimilarEntries(molVec, 6);
                List<int[]> candidates = new ArrayList<>();
                for (int i : top6) {
                    if (i == idx) continue;
                    candidates.add(new int[]{i});
                    if (candidates.size() == 5) break;
                }
                candidates.sort(Comparator.comparingDouble(c -> carbonScores.getOrDefault(molIndex.get(c[0]), Double.MAX_VALUE)));
                for (int[] c : candidates) {
                    int i = c[0];
                    String name = molIndex.get(i);
                    double carbon = carbonScores.getOrDefault(name, -1.0);
                    System.out.printf("    * %s  [shared: %d | %.2f kgCO2eq/kg]%n",
                        name, molDB.getSharedMolecules(molVec, molDB.getEntry(i)), carbon);
                }
            }

        } else {
            // Ingredient mode
            String queryName = String.join(" ", args);

            int queryIndex = findIndex(molIndex, queryName);
            if (queryIndex == -1) {
                System.out.println("Ingredient not found: " + queryName);
                System.out.println("Ingredients containing that term:");
                molIndex.stream()
                    .filter(n -> n.toLowerCase().contains(queryName.toLowerCase()))
                    .forEach(n -> System.out.println("  - " + n));
                return;
            }

            System.out.println("Query: " + molIndex.get(queryIndex));

            byte[] molVector = molDB.getEntry(queryIndex);
            byte[] flvVector = flvDB.getEntry(queryIndex);

            System.out.println("\n=== Top 3 NUS Alternatives (by molecule similarity) ===");
            for (int i : molNusDB.getSimilarEntries(molVector, 3)) {
                String name = nusIndex.get(i);
                double carbon = carbonScores.getOrDefault(name, -1.0);
                System.out.printf("  - %s  [shared: %d | %.2f kgCO2eq/kg]%n",
                    name, molNusDB.getSharedMolecules(molVector, molNusDB.getEntry(i)), carbon);
            }

            System.out.println("\n=== Top 15 Similar Ingredients (by molecule similarity, sorted by carbon) ===");
            int[] top15 = molDB.getSimilarEntries(molVector, 16);
            List<int[]> molCandidates = new ArrayList<>();
            for (int i : top15) {
                if (i == queryIndex) continue;
                molCandidates.add(new int[]{i});
                if (molCandidates.size() == 15) break;
            }
            molCandidates.sort(Comparator.comparingDouble(c -> carbonScores.getOrDefault(molIndex.get(c[0]), Double.MAX_VALUE)));
            for (int[] c : molCandidates) {
                int i = c[0];
                String name = molIndex.get(i);
                double carbon = carbonScores.getOrDefault(name, -1.0);
                System.out.printf("  - %s  [shared: %d | %.2f kgCO2eq/kg]%n",
                    name, molDB.getSharedMolecules(molVector, molDB.getEntry(i)), carbon);
            }

            System.out.println("\n=== Top 3 NUS Alternatives (by flavor descriptors) ===");
            for (int i : flvNusDB.getSimilarEntries(flvVector, 3)) {
                String name = flvNusIndex.get(i);
                double carbon = carbonScores.getOrDefault(name, -1.0);
                System.out.printf("  - %s  [shared: %d | %.2f kgCO2eq/kg]%n",
                    name, flvNusDB.getSharedMolecules(flvVector, flvNusDB.getEntry(i)), carbon);
            }

            System.out.println("\n=== Top 15 Similar Ingredients (by flavor descriptors, sorted by carbon) ===");
            int[] top15flv = flvDB.getSimilarEntries(flvVector, 16);
            List<int[]> flvCandidates = new ArrayList<>();
            for (int i : top15flv) {
                if (i == queryIndex) continue;
                flvCandidates.add(new int[]{i});
                if (flvCandidates.size() == 15) break;
            }
            flvCandidates.sort(Comparator.comparingDouble(c -> carbonScores.getOrDefault(flvIndex.get(c[0]), Double.MAX_VALUE)));
            for (int[] c : flvCandidates) {
                int i = c[0];
                String name = flvIndex.get(i);
                double carbon = carbonScores.getOrDefault(name, -1.0);
                System.out.printf("  - %s  [shared: %d | %.2f kgCO2eq/kg]%n",
                    name, flvDB.getSharedMolecules(flvVector, flvDB.getEntry(i)), carbon);
            }
        }
    }

    static Map<String, List<String>> loadRecipeMap(String path) throws IOException {
        Map<String, List<String>> map = new HashMap<>();
        List<String> lines = Files.readAllLines(Paths.get(path), java.nio.charset.StandardCharsets.UTF_8);
        for (int i = 1; i < lines.size(); i++) { // skip header
            String line = lines.get(i);
            // CSV: "Title","Ingredients" — handle quoted fields
            int firstComma = findFirstUnquotedComma(line);
            if (firstComma == -1) continue;
            String title = unquote(line.substring(0, firstComma).trim());
            String ingredientStr = unquote(line.substring(firstComma + 1).trim());
            List<String> ingredients = new ArrayList<>();
            for (String ing : ingredientStr.split(",")) {
                ingredients.add(ing.trim());
            }
            map.put(title, ingredients);
        }
        return map;
    }

    static int findFirstUnquotedComma(String line) {
        boolean inQuotes = false;
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (c == '"') inQuotes = !inQuotes;
            else if (c == ',' && !inQuotes) return i;
        }
        return -1;
    }

    static String unquote(String s) {
        if (s.startsWith("\"") && s.endsWith("\"")) {
            s = s.substring(1, s.length() - 1);
        }
        return s.replace("\"\"", "\"");
    }

    static String findRecipe(Map<String, List<String>> recipeMap, String name) {
        for (String title : recipeMap.keySet()) {
            if (title.equalsIgnoreCase(name)) return title;
        }
        // partial match fallback
        for (String title : recipeMap.keySet()) {
            if (title.toLowerCase().contains(name.toLowerCase())) return title;
        }
        return null;
    }

    static Map<String, Double> loadCarbonScores(String path) throws IOException {
        Map<String, Double> map = new HashMap<>();
        String content = new String(Files.readAllBytes(Paths.get(path)), java.nio.charset.StandardCharsets.UTF_8);
        int i = 0;
        while (i < content.length()) {
            int keyStart = content.indexOf('"', i);
            if (keyStart == -1) break;
            int keyEnd = content.indexOf('"', keyStart + 1);
            if (keyEnd == -1) break;
            String key = content.substring(keyStart + 1, keyEnd);
            int colon = content.indexOf(':', keyEnd + 1);
            if (colon == -1) break;
            int valStart = colon + 1;
            while (valStart < content.length() && Character.isWhitespace(content.charAt(valStart))) valStart++;
            int valEnd = valStart;
            while (valEnd < content.length() && (Character.isDigit(content.charAt(valEnd)) || content.charAt(valEnd) == '.' || content.charAt(valEnd) == '-')) valEnd++;
            if (valEnd > valStart) {
                try {
                    double val = Double.parseDouble(content.substring(valStart, valEnd));
                    map.put(key, val);
                } catch (NumberFormatException ignored) {}
            }
            i = valEnd;
        }
        return map;
    }

    static int findIndex(List<String> index, String name) {
        for (int i = 0; i < index.size(); i++) {
            if (index.get(i).equalsIgnoreCase(name)) return i;
        }
        return -1;
    }
}
