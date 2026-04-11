import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.Arrays;

public class ghettoDB {

    private final byte[][] entries;

    public ghettoDB(String path, int entrySize) throws IOException {
        byte[] raw = Files.readAllBytes(Paths.get(path));
        int count = raw.length / entrySize;
        entries = new byte[count][entrySize];
        for (int i = 0; i < count; i++) {
            System.arraycopy(raw, i * entrySize, entries[i], 0, entrySize);
        }
    }

    // Returns indices into entries[], sorted by shared molecule count descending
    public int[] getSimilarEntries(byte[] key, int limit) {
        Integer[] indices = new Integer[entries.length];
        double[] scores = new double[entries.length];
        for (int i = 0; i < entries.length; i++) {
            indices[i] = i;
            scores[i] = getJaccardSimilarity(entries[i], key);
        }
        Arrays.sort(indices, (a, b) -> Double.compare(scores[b], scores[a]));
        return Arrays.stream(indices).limit(limit).mapToInt(Integer::intValue).toArray();
    }

    public byte[] getEntry(int index) {
        return entries[index];
    }

    public int size() {
        return entries.length;
    }

    public int getSharedMolecules(byte[] a, byte[] b) {
        int shared = 0;
        for (int i = 0; i < a.length; i++) {
            shared += Integer.bitCount((a[i] & 0xFF) & (b[i] & 0xFF));
        }
        return shared;
    }

    public double getJaccardSimilarity(byte[] a, byte[] b) {
        int intersection = 0, union = 0;
        for (int i = 0; i < a.length; i++) {
            int ai = a[i] & 0xFF, bi = b[i] & 0xFF;
            intersection += Integer.bitCount(ai & bi);
            union += Integer.bitCount(ai | bi);
        }
        return union == 0 ? 1.0 : (double) intersection / union;
    }
}
