package uz.unnarsx.cherrygram.chats.ui;
import java.io.File;
import java.nio.file.Files;
import java.util.function.Supplier;
public final class MessageMenuMediaFilesTest {
    static int checks;
    static void check(boolean condition) {
        checks++;
        if (!condition) throw new AssertionError("file lookup assertion " + checks);
    }
    public static void main(String[] args) throws Exception {
        File directory = Files.createTempDirectory("menu-media-test").toFile();
        File attachment = new File(directory, "attachment");
        File cached = new File(directory, "cache");
        File missing = new File(directory, "absent");
        try {
            check(attachment.createNewFile());
            check(cached.createNewFile());
            Supplier<File> forbidden = () -> {throw new AssertionError("unnecessary fallback");};
            check(MessageMenuMediaFiles.existing(attachment.getPath(), forbidden).equals(attachment));
            check(MessageMenuMediaFiles.forExternalVideo(attachment.getPath(), forbidden).equals(attachment));
            for (String path : new String[]{null, "", missing.getPath()}) {
                int[] calls = {0};
                Supplier<File> fallback = () -> { calls[0]++; return cached; };
                check(MessageMenuMediaFiles.existing(path, fallback) == cached);
                check(calls[0] == 1);
                check(MessageMenuMediaFiles.forExternalVideo(path, fallback) == cached);
                check(calls[0] == 2);
            }
            check(MessageMenuMediaFiles.existing("", () -> missing) == null);
            check(MessageMenuMediaFiles.forExternalVideo("", () -> missing) == missing);
            check(MessageMenuMediaFiles.existing(null, () -> null) == null);
            check(MessageMenuMediaFiles.forExternalVideo(null, () -> null) == null);
            RuntimeException error = new RuntimeException("lookup failed");
            try {
                MessageMenuMediaFiles.existing("", () -> {throw error;});
                throw new AssertionError("lookup failure swallowed");
            } catch (RuntimeException actual) {check(actual == error);}
        } finally {
            Files.deleteIfExists(attachment.toPath());
            Files.deleteIfExists(cached.toPath());
            Files.deleteIfExists(directory.toPath());
        }
        System.out.println("PASS " + checks + " menu media-file assertions");
    }
}
