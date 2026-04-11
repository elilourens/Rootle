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
        int[] scores = new int[entries.length];
        for (int i = 0; i < entries.length; i++) {
            indices[i] = i;
            scores[i] = getSharedMolecules(entries[i], key);
        }
        Arrays.sort(indices, (a, b) -> scores[b] - scores[a]);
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

   
}
