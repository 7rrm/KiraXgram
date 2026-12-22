package uz.unnarsx.cherrygram.selfdestruct;

import java.io.BufferedInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.Locale;

/**
 * Stages an already available local file in a caller-owned temporary directory.
 * This is not a public gallery save, upload, decryption, or burn operation.
 * The caller owns a successfully returned file and must eventually remove it.
 */
public final class X5VerifiedMediaCopy {
    private X5VerifiedMediaCopy() {}

    public static File stage(File source, File ownedDirectory) throws IOException {
        if (source == null || ownedDirectory == null || !source.isFile() || !source.canRead()
                || source.length() <= 0 || !ownedDirectory.isDirectory()
                || source.getName().toLowerCase(Locale.ROOT).endsWith(".enc")) {
            throw new IOException("Media is unavailable or cannot be staged");
        }
        long sourceLength = source.length();
        File staged = File.createTempFile("x5_self_media_", ".tmp", ownedDirectory);
        boolean complete = false;
        try {
            long copied = 0;
            try (FileInputStream input = new FileInputStream(source);
                    FileOutputStream output = new FileOutputStream(staged)) {
                byte[] buffer = new byte[32768];
                int count;
                while ((count = input.read(buffer)) != -1) {
                    output.write(buffer, 0, count);
                    copied += count;
                }
                output.flush();
                output.getFD().sync();
            }
            if (copied != sourceLength || staged.length() != sourceLength
                    || source.length() != sourceLength || !matches(source, staged)) {
                throw new IOException("Media staging could not be verified");
            }
            complete = true;
            return staged;
        } finally {
            if (!complete && staged.exists() && !staged.delete()) {
                staged.deleteOnExit();
            }
        }
    }

    private static boolean matches(File source, File staged) throws IOException {
        try (BufferedInputStream left = new BufferedInputStream(new FileInputStream(source));
                BufferedInputStream right = new BufferedInputStream(new FileInputStream(staged))) {
            byte[] a = new byte[32768], b = new byte[32768];
            int count;
            while ((count = left.read(a)) != -1) {
                int offset = 0;
                while (offset < count) {
                    int read = right.read(b, offset, count - offset);
                    if (read < 0) return false;
                    offset += read;
                }
                for (int i = 0; i < count; i++) if (a[i] != b[i]) return false;
            }
            return right.read() == -1;
        }
    }
}
