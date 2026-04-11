import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.PriorityQueue;

public class ghettoDB {

    private final byte[][] entries;

    public ghettoDB(String path, int entrySize) throws IOException {
        byte[] raw = Files.readAllBytes(Paths.get(path));
        if (raw.length % entrySize != 0)
            throw new IOException("Misaligned binary file: " + path +
                " (" + raw.length + " bytes, entry size " + entrySize + ")");
        int count = raw.length / entrySize;
        entries = new byte[count][entrySize];
        for (int i = 0; i < count; i++) {
            System.arraycopy(raw, i * entrySize, entries[i], 0, entrySize);
        }
    }

    // Returns indices into entries[], sorted by Jaccard similarity descending.
    // Uses a min-heap of size `limit` to avoid sorting the full array.
    public int[] getSimilarEntries(byte[] key, int limit) {
        // min-heap on score: evict lowest when full, keeping top `limit`
        PriorityQueue<double[]> heap = new PriorityQueue<>(
            limit + 1, (a, b) -> Double.compare(a[1], b[1])
        );
        for (int i = 0; i < entries.length; i++) {
            double score = getJaccardSimilarity(entries[i], key);
            heap.offer(new double[]{i, score});
            if (heap.size() > limit) heap.poll();
        }
        // drain lowest-first, then reverse so result is descending
        int[] result = new int[heap.size()];
        int pos = heap.size() - 1;
        while (!heap.isEmpty()) {
            result[pos--] = (int) heap.poll()[0];
        }
        return result;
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
        return union == 0 ? 0.0 : (double) intersection / union;
    }
}
