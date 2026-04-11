import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.List;

public class Main {

    static final int ENTRY_SIZE = 224;
    static final String DB_PATH = "db.bin";
    static final String INDEX_PATH = "index.txt";

    public static void main(String[] args) throws IOException {
        ghettoDB db = new ghettoDB(DB_PATH, ENTRY_SIZE);
        List<String> index = Files.readAllLines(Paths.get(INDEX_PATH));

        System.out.println("Loaded " + db.size() + " ingredients from " + DB_PATH);

        // Look up similar ingredients to the first entry (index 0)
        String queryName = index.get(0);
        byte[] queryVector = db.getEntry(0);

        System.out.println("\nFinding ingredients similar to: " + queryName);
        int[] similar = db.getSimilarEntries(queryVector, 10);

        for (int i : similar) {
            System.out.printf("  - %s (shared molecules: %d)%n", index.get(i), db.getSharedMolecules(queryVector, db.getEntry(i)));
        }
    }
}
