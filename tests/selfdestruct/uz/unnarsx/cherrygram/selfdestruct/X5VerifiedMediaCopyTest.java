package uz.unnarsx.cherrygram.selfdestruct;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.util.Arrays;

public final class X5VerifiedMediaCopyTest {
    private static void check(boolean value, String label) {
        if (!value) throw new AssertionError(label);
    }

    private static void reject(File source, File directory) throws Exception {
        try {
            File unexpected = X5VerifiedMediaCopy.stage(source, directory);
            unexpected.delete();
            throw new AssertionError("expected rejection");
        } catch (IOException expected) {
            // Expected: an unavailable or explicitly encrypted file is not staged.
        }
    }

    public static void main(String[] args) throws Exception {
        File root = Files.createTempDirectory("x5-test-copy-").toFile();
        File source = new File(root, "source.jpg");
        File targetDir = new File(root, "owned");
        check(targetDir.mkdir(), "make directory");
        byte[] data = new byte[100003];
        new java.util.Random(42).nextBytes(data);
        try {
            try (FileOutputStream output = new FileOutputStream(source)) { output.write(data); }
            File staged = X5VerifiedMediaCopy.stage(source, targetDir);
            check(staged.isFile() && staged.getParentFile().equals(targetDir), "staged in owned directory");
            check(Arrays.equals(data, Files.readAllBytes(staged.toPath())), "byte-exact copy");
            check(Arrays.equals(data, Files.readAllBytes(source.toPath())), "source unchanged");
            check(staged.delete(), "delete owned staged copy");
            File empty = new File(root, "empty.jpg");
            check(empty.createNewFile(), "empty file");
            reject(empty, targetDir);
            File encrypted = new File(root, "media.ENC");
            try (FileOutputStream output = new FileOutputStream(encrypted)) { output.write(data); }
            reject(encrypted, targetDir);
            reject(new File(root, "missing"), targetDir);
            reject(source, new File(root, "missing-directory"));
            check(targetDir.list().length == 0, "no stage left by rejection");
        } finally {
            File[] staged = targetDir.listFiles();
            if (staged != null) for (File file : staged) file.delete();
            targetDir.delete();
            File[] remaining = root.listFiles();
            if (remaining != null) for (File file : remaining) file.delete();
            root.delete();
        }
        System.out.println("X5VerifiedMediaCopyTest passed");
    }
}
