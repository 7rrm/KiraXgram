package org.telegram.messenger;

import java.io.ByteArrayOutputStream;
import java.io.EOFException;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.Inet6Address;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.net.SocketTimeoutException;
import java.net.UnknownHostException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Arrays;
import javax.crypto.Cipher;
import javax.crypto.Mac;
import javax.crypto.spec.IvParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import org.telegram.tgnet.ConnectionsManager;

/**
 * Minimal MTProto proxy prober used by {@link AutoProxyController}.
 *
 * <p>Ported from AuraGramX (Nagram-based) sources. The only adaptation is
 * {@link #buildTlsHello(byte[])}, a pure-Java replacement for the APK's
 * {@code native_buildTlsHello} (which this fork's native layer does not
 * provide): it builds an ordinary TLS ClientHello whose 32-byte random
 * field sits at bytes [11, 43), matching the layout {@link Wire#fakeTls}
 * patches with the HMAC of an "ee" secret.
 */
public final class MtProxyProbe {
    private static final int MAX_FRAME = 1024;
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final int REQ_PQ_MULTI = -1099002127;
    private static final int RES_PQ = 85337187;

    public interface HelloBuilder {
        byte[] build(byte[] domain);
    }

    public enum Reason {
        NONE,
        DNS,
        REFUSED,
        CONNECT_TIMEOUT,
        BAD_SECRET,
        HANDSHAKE,
        NO_ANSWER,
        BAD_ANSWER,
        CLOSED
    }

    public static final class Result {
        public int answered;
        public int asked;
        public long bytes;
        public Reason reason = Reason.NO_ANSWER;
        public int connectMs = -1;
        public int handshakeMs = -1;
        public int firstAnswerMs = -1;
        public int rttMs = -1;
        public int jitterMs = -1;

        public boolean ok() {
            return this.reason == Reason.NONE;
        }

        public int setupMs() {
            int i = this.connectMs;
            if (i < 0 || this.firstAnswerMs < 0) {
                return -1;
            }
            return i + Math.max(0, this.handshakeMs) + this.firstAnswerMs;
        }
    }

    private MtProxyProbe() {
    }

    public static byte[] decodeSecret(String text) {
        byte[] bArr;
        if (text == null || text.isEmpty()) {
            return null;
        }
        boolean z = true;
        for (int i = 0; i < text.length() && z; i++) {
            z = text.charAt(i) < 128 && Character.digit(text.charAt(i), 16) >= 0;
        }
        if (z) {
            int length = text.length() / 2;
            bArr = new byte[length];
            for (int i2 = 0; i2 < length; i2++) {
                int i3 = i2 * 2;
                bArr[i2] = (byte) ((Character.digit(text.charAt(i3), 16) * 16) + Character.digit(text.charAt(i3 + 1), 16));
            }
        } else {
            int length2 = text.length();
            while (length2 > 0 && text.charAt(length2 - 1) == '=') {
                length2--;
            }
            int i4 = (length2 * 6) / 8;
            byte[] bArr2 = new byte[i4];
            int i5 = 0;
            int i6 = 0;
            int i7 = 0;
            for (int i8 = 0; i8 < length2; i8++) {
                char cCharAt = text.charAt(i8);
                int i9 = (cCharAt < 'A' || cCharAt > 'Z') ? (cCharAt < 'a' || cCharAt > 'z') ? (cCharAt < '0' || cCharAt > '9') ? (cCharAt == '-' || cCharAt == '+') ? 62 : (cCharAt == '_' || cCharAt == '/') ? 63 : -1 : cCharAt + 4 : cCharAt - 'G' : cCharAt - 'A';
                if (i9 < 0) {
                    return null;
                }
                i5 = ((i5 << 6) | i9) & 65535;
                int i10 = i6 + 6;
                if (i10 >= 8) {
                    i6 -= 2;
                    if (i7 < i4) {
                        bArr2[i7] = (byte) (i5 >> i6);
                        i7++;
                    }
                } else {
                    i6 = i10;
                }
            }
            bArr = bArr2;
        }
        if (bArr.length < 16) {
            return null;
        }
        if ((bArr[0] & 255) == 238 && bArr.length > 17) {
            for (int i11 = 17; i11 < bArr.length; i11++) {
                int i12 = bArr[i11] & 255;
                if (i12 <= 32 || i12 >= 127) {
                    return null;
                }
            }
            if (bArr.length - 17 > 253) {
                return null;
            }
        }
        return bArr;
    }

    public static int kind(byte[] secret) {
        if (secret != null && secret.length >= 17) {
            int i = secret[0] & 255;
            if (i == 238 && secret.length > 17) {
                return 2;
            }
            if (i == 221) {
                return 1;
            }
        }
        return 0;
    }

    static boolean isPrivate(InetAddress a) {
        return a.isLoopbackAddress() || a.isAnyLocalAddress() || a.isLinkLocalAddress() || a.isSiteLocalAddress() || a.isMulticastAddress();
    }

    public static Result run(String address, int port, String secret, int dc, int exchanges, int timeoutMs, long unixTime, boolean allowPrivate, HelloBuilder builder) throws UnknownHostException {
        Result result = new Result();
        byte[] secretBytes = decodeSecret(secret);
        if (secretBytes == null) {
            result.reason = Reason.BAD_SECRET;
            result.bytes = 150;
            return result;
        }
        InetAddress inetAddress;
        try {
            inetAddress = InetAddress.getByName(address);
        } catch (UnknownHostException e) {
            result.reason = Reason.DNS;
            result.bytes = 150;
            return result;
        }
        if (!allowPrivate && isPrivate(inetAddress)) {
            result.reason = Reason.DNS;
            result.bytes = 150;
            return result;
        }
        Wire wire = new Wire();
        long t0 = now();
        long deadline = t0 + timeoutMs;
        Socket socket = new Socket();
        try {
            socket.setTcpNoDelay(true);
            try {
                socket.connect(new InetSocketAddress(inetAddress, port), remaining(deadline));
            } catch (SocketTimeoutException e) {
                result.reason = Reason.CONNECT_TIMEOUT;
                return result;
            } catch (Exception e) {
                result.reason = Reason.REFUSED;
                return result;
            }
            result.connectMs = since(t0);
            wire.open(socket, deadline);
            int kind = kind(secretBytes);
            byte[] key;
            boolean padded;
            if (kind == 2) {
                key = Arrays.copyOfRange(secretBytes, 1, 17);
                padded = true;
                long hsStart = now();
                boolean ok = wire.fakeTls(builder, key, Arrays.copyOfRange(secretBytes, 17, secretBytes.length), unixTime);
                if (!ok) {
                    result.reason = Reason.HANDSHAKE;
                    return result;
                }
                result.handshakeMs = since(hsStart);
            } else if (kind == 1) {
                key = Arrays.copyOfRange(secretBytes, 1, 17);
                padded = true;
            } else {
                key = Arrays.copyOfRange(secretBytes, 0, 16);
                padded = false;
            }
            wire.obfuscate(key, padded, dc);
            exchange(result, wire, exchanges, unixTime);
            return result;
        } catch (EOFException e) {
            result.reason = result.answered > 0 ? Reason.NONE : result.asked == 0 ? Reason.HANDSHAKE : Reason.CLOSED;
            return result;
        } catch (SocketTimeoutException e) {
            result.reason = result.answered > 0 ? Reason.NONE : result.asked == 0 ? Reason.HANDSHAKE : Reason.NO_ANSWER;
            return result;
        } catch (Exception e) {
            result.reason = Reason.BAD_ANSWER;
            return result;
        } finally {
            result.bytes = wire.payload + (wire.packets * 52L) + (result.connectMs >= 0 ? 400 : 180);
            try {
                socket.close();
            } catch (Exception ignored) {
            }
        }
    }

    private static void exchange(Result r, Wire wire, int exchanges, long unixTime) throws Exception {
        int[] samples = new int[Math.max(0, exchanges)];
        int count = 0;
        try {
            for (int i = 0; i < exchanges; i++) {
                byte[] nonce = new byte[16];
                RANDOM.nextBytes(nonce);
                byte[] message = new byte[40];
                putLong(message, 8, (unixTime << 32) | ((long) (i + 1) << 20));
                putInt(message, 16, 20);
                putInt(message, 20, REQ_PQ_MULTI);
                System.arraycopy(nonce, 0, message, 24, 16);
                r.asked++;
                long start = System.nanoTime();
                wire.send(message);
                byte[] resp = wire.receive();
                int ms = since(start);
                if (resp.length >= 40 && getInt(resp, 20) == RES_PQ && Arrays.equals(Arrays.copyOfRange(resp, 24, 40), nonce)) {
                    r.answered++;
                    r.reason = Reason.NONE;
                    if (i == 0) {
                        r.firstAnswerMs = ms;
                    } else {
                        samples[count++] = ms;
                    }
                } else {
                    if (r.answered == 0) {
                        r.reason = Reason.BAD_ANSWER;
                    }
                    break;
                }
            }
        } finally {
            if (count > 0) {
                int[] sorted = Arrays.copyOf(samples, count);
                Arrays.sort(sorted);
                if (count % 2 == 1) {
                    r.rttMs = sorted[count / 2];
                } else {
                    r.rttMs = (sorted[count / 2 - 1] + sorted[count / 2]) / 2;
                }
            }
            if (count > 1) {
                int sum = 0;
                for (int i = 1; i < count; i++) {
                    sum += Math.abs(samples[i] - samples[i - 1]);
                }
                r.jitterMs = sum / (count - 1);
            }
        }
    }

    /**
     * Pure-Java replacement for {@code ConnectionsManager.native_buildTlsHello}:
     * builds a TLS 1.2 ClientHello carrying the given SNI domain. The random
     * field lands at bytes [11, 43) of the record, exactly where
     * {@link Wire#fakeTls} expects to patch the secret HMAC.
     */
    public static byte[] buildTlsHello(byte[] domain) {
        String host = domain == null ? "" : new String(domain, StandardCharsets.UTF_8);
        try {
            ByteArrayOutputStream body = new ByteArrayOutputStream();
            body.write(0x03);
            body.write(0x03);
            byte[] random = new byte[32];
            RANDOM.nextBytes(random);
            body.write(random);
            byte[] session = new byte[32];
            RANDOM.nextBytes(session);
            body.write(session.length);
            body.write(session);
            int[] suites = {0x1301, 0x1302, 0x1303, 0xc02b, 0xc02f, 0xcca9, 0xcca8, 0xc02c, 0xc030, 0x009c, 0x009d, 0x002f, 0x0035};
            body.write((suites.length * 2) >> 8);
            body.write(suites.length * 2);
            for (int s : suites) {
                body.write(s >> 8);
                body.write(s);
            }
            body.write(1);
            body.write(0);

            ByteArrayOutputStream ext = new ByteArrayOutputStream();
            if (!host.isEmpty()) {
                byte[] hb = host.getBytes(StandardCharsets.UTF_8);
                ByteArrayOutputStream data = new ByteArrayOutputStream();
                data.write((hb.length + 3) >> 8);
                data.write(hb.length + 3);
                data.write(0);
                data.write(hb.length >> 8);
                data.write(hb.length);
                data.write(hb);
                writeExtension(ext, 0, data.toByteArray());
            }
            {
                ByteArrayOutputStream data = new ByteArrayOutputStream();
                int[] groups = {29, 23, 24, 25};
                data.write(groups.length * 2 >> 8);
                data.write(groups.length * 2);
                for (int g : groups) {
                    data.write(g >> 8);
                    data.write(g);
                }
                writeExtension(ext, 10, data.toByteArray());
            }
            {
                writeExtension(ext, 11, new byte[]{1, 0});
            }
            {
                ByteArrayOutputStream data = new ByteArrayOutputStream();
                int[] sigs = {0x0403, 0x0804, 0x0401, 0x0503, 0x0805, 0x0501, 0x0806, 0x0601, 0x0201, 0x0203};
                data.write(sigs.length * 2 >> 8);
                data.write(sigs.length * 2);
                for (int s : sigs) {
                    data.write(s >> 8);
                    data.write(s);
                }
                writeExtension(ext, 13, data.toByteArray());
            }
            {
                ByteArrayOutputStream data = new ByteArrayOutputStream();
                data.write(2);
                data.write(0x03);
                data.write(0x04);
                data.write(0x03);
                data.write(0x03);
                writeExtension(ext, 43, data.toByteArray());
            }
            {
                writeExtension(ext, 45, new byte[]{1});
            }
            {
                ByteArrayOutputStream data = new ByteArrayOutputStream();
                byte[] pub = new byte[32];
                RANDOM.nextBytes(pub);
                data.write(0);
                data.write(34);
                data.write(0);
                data.write(29);
                data.write(0);
                data.write(32);
                data.write(pub);
                writeExtension(ext, 51, data.toByteArray());
            }
            {
                ByteArrayOutputStream data = new ByteArrayOutputStream();
                data.write(0);
                data.write(3 + 9);
                data.write(2);
                data.write('h');
                data.write('2');
                data.write(8);
                byte[] a = "http/1.1".getBytes(StandardCharsets.US_ASCII);
                data.write(a);
                writeExtension(ext, 16, data.toByteArray());
            }
            byte[] extBytes = ext.toByteArray();
            body.write(extBytes.length >> 8);
            body.write(extBytes.length);
            body.write(extBytes);

            byte[] bodyBytes = body.toByteArray();
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            out.write(22);
            out.write(3);
            out.write(1);
            int recordLen = bodyBytes.length + 4;
            out.write(recordLen >> 8);
            out.write(recordLen);
            out.write(1);
            out.write(bodyBytes.length >> 16);
            out.write(bodyBytes.length >> 8);
            out.write(bodyBytes.length);
            out.write(bodyBytes);
            return out.toByteArray();
        } catch (IOException e) {
            return null;
        }
    }

    private static void writeExtension(ByteArrayOutputStream out, int type, byte[] data) {
        out.write(type >> 8);
        out.write(type);
        out.write(data.length >> 8);
        out.write(data.length);
        out.write(data, 0, data.length);
    }

    private static final class Wire {
        long deadline;
        Cipher decrypt;
        Cipher encrypt;
        boolean firstTlsWrite;
        byte[] header;
        InputStream in;
        OutputStream out;
        int packets;
        boolean padded;
        long payload;
        int recordLeft;
        Socket socket;
        boolean tls;

        private Wire() {
            this.firstTlsWrite = true;
        }

        void open(Socket s, long until) throws IOException {
            this.socket = s;
            this.deadline = until;
            this.in = s.getInputStream();
            this.out = s.getOutputStream();
        }

        void write(byte[] data) throws IOException {
            this.out.write(data);
            this.out.flush();
            this.payload += data.length;
            this.packets += (data.length / 1400) + 2;
        }

        void readFully(byte[] target, int offset, int length) throws IOException {
            while (length > 0) {
                this.socket.setSoTimeout(MtProxyProbe.remaining(this.deadline));
                int i = this.in.read(target, offset, length);
                if (i < 0) {
                    throw new EOFException();
                }
                this.payload += i;
                offset += i;
                length -= i;
            }
        }

        boolean fakeTls(HelloBuilder builder, byte[] key, byte[] domain, long unixTime) throws Exception {
            byte[] bArrBuild = builder == null ? null : builder.build(domain);
            if (bArrBuild != null && bArrBuild.length >= 43) {
                Arrays.fill(bArrBuild, 11, 43, (byte) 0);
                Mac mac = Mac.getInstance("HmacSHA256");
                mac.init(new SecretKeySpec(key, "HmacSHA256"));
                byte[] bArrDoFinal = mac.doFinal(bArrBuild);
                for (int i = 0; i < 4; i++) {
                    int i2 = i + 28;
                    bArrDoFinal[i2] = (byte) (bArrDoFinal[i2] ^ ((byte) (unixTime >> (i * 8))));
                }
                System.arraycopy(bArrDoFinal, 0, bArrBuild, 11, 32);
                write(bArrBuild);
                byte[] bArr = new byte[5];
                readFully(bArr, 0, 5);
                if (bArr[0] == 22 && bArr[1] == 3 && bArr[2] == 3) {
                    int i3 = (bArr[4] & 255) | ((bArr[3] & 255) << 8);
                    int i4 = i3 + 5;
                    byte[] bArrCopyOf = Arrays.copyOf(bArr, i3 + 16);
                    readFully(bArrCopyOf, 5, i3 + 11);
                    byte[] bArr2 = {20, 3, 3, 0, 1, 1, 23, 3, 3};
                    if (i3 >= 38 && Arrays.equals(bArr2, Arrays.copyOfRange(bArrCopyOf, i4, i3 + 14))) {
                        int i5 = ((bArrCopyOf[i3 + 14] & 255) << 8) | (bArrCopyOf[i3 + 15] & 255);
                        int length = bArrCopyOf.length;
                        byte[] bArrCopyOf2 = Arrays.copyOf(bArrCopyOf, length + i5);
                        readFully(bArrCopyOf2, length, i5);
                        this.packets += (bArrCopyOf2.length / 1400) + 2;
                        byte[] bArrCopyOfRange = Arrays.copyOfRange(bArrCopyOf2, 11, 43);
                        Arrays.fill(bArrCopyOf2, 11, 43, (byte) 0);
                        mac.update(bArrDoFinal);
                        this.tls = true;
                        return MessageDigest.isEqual(bArrCopyOfRange, mac.doFinal(bArrCopyOf2));
                    }
                }
            }
            return false;
        }

        void obfuscate(byte[] key, boolean paddedFrames, int dc) throws Exception {
            int i;
            this.padded = paddedFrames;
            byte[] bArr = new byte[64];
            while (true) {
                MtProxyProbe.RANDOM.nextBytes(bArr);
                int i2 = MtProxyProbe.getInt(bArr, 0);
                if ((bArr[0] & 255) != 239 && i2 != 1145128264 && i2 != 1414745936 && i2 != 542393671 && i2 != 1230262351 && i2 != -286331154 && i2 != -572662307 && i2 != 33620758 && MtProxyProbe.getInt(bArr, 4) != 0) {
                    break;
                }
            }
            Arrays.fill(bArr, 56, 60, (byte) (this.padded ? 221 : 239));
            bArr[60] = (byte) dc;
            bArr[61] = (byte) (dc >> 8);
            byte[] bArr2 = new byte[48];
            for (i = 0; i < 48; i++) {
                bArr2[i] = bArr[55 - i];
            }
            this.encrypt = cipher(Arrays.copyOfRange(bArr, 8, 56), key);
            this.decrypt = cipher(bArr2, key);
            System.arraycopy(this.encrypt.update(bArr), 56, bArr, 56, 8);
            this.header = bArr;
        }

        private static Cipher cipher(byte[] material, byte[] key) throws Exception {
            MessageDigest messageDigest = MessageDigest.getInstance("SHA-256");
            messageDigest.update(material, 0, 32);
            Cipher cipher = Cipher.getInstance("AES/CTR/NoPadding");
            cipher.init(1, new SecretKeySpec(messageDigest.digest(key), "AES"), new IvParameterSpec(material, 32, 16));
            return cipher;
        }

        void send(byte[] message) throws IOException {
            byte[] bArr;
            if (this.padded) {
                int iNextInt = MtProxyProbe.RANDOM.nextInt(16);
                bArr = new byte[message.length + 4 + iNextInt];
                MtProxyProbe.RANDOM.nextBytes(bArr);
                MtProxyProbe.putInt(bArr, 0, message.length + iNextInt);
                System.arraycopy(message, 0, bArr, 4, message.length);
            } else {
                byte[] bArr2 = new byte[message.length + 1];
                bArr2[0] = (byte) (message.length / 4);
                System.arraycopy(message, 0, bArr2, 1, message.length);
                bArr = bArr2;
            }
            byte[] bArrUpdate = this.encrypt.update(bArr);
            byte[] bArr3 = this.header;
            if (bArr3 != null) {
                byte[] bArrCopyOf = Arrays.copyOf(bArr3, bArrUpdate.length + 64);
                System.arraycopy(bArrUpdate, 0, bArrCopyOf, 64, bArrUpdate.length);
                this.header = null;
                bArrUpdate = bArrCopyOf;
            }
            if (this.tls) {
                boolean z = this.firstTlsWrite;
                int i = z ? 6 : 0;
                int i2 = i + 5;
                byte[] bArr4 = new byte[bArrUpdate.length + i2];
                if (z) {
                    System.arraycopy(new byte[]{20, 3, 3, 0, 1, 1}, 0, bArr4, 0, 6);
                    this.firstTlsWrite = false;
                }
                bArr4[i] = 23;
                bArr4[i + 1] = 3;
                bArr4[i + 2] = 3;
                bArr4[i + 3] = (byte) (bArrUpdate.length >> 8);
                bArr4[i + 4] = (byte) bArrUpdate.length;
                System.arraycopy(bArrUpdate, 0, bArr4, i2, bArrUpdate.length);
                bArrUpdate = bArr4;
            }
            write(bArrUpdate);
        }

        private byte[] plain(int length) throws IOException {
            byte[] bArr = new byte[length];
            int i = 0;
            while (i < length) {
                boolean z = this.tls;
                if (z && this.recordLeft == 0) {
                    byte[] bArr2 = new byte[5];
                    readFully(bArr2, 0, 5);
                    if (bArr2[0] != 23) {
                        throw new EOFException();
                    }
                    this.recordLeft = ((bArr2[3] & 255) << 8) | (bArr2[4] & 255);
                } else {
                    int iMin = z ? Math.min(this.recordLeft, length - i) : length;
                    readFully(bArr, i, iMin);
                    i += iMin;
                    this.recordLeft -= iMin;
                }
            }
            return this.decrypt.update(bArr);
        }

        byte[] receive() throws IOException {
            int i;
            int maxFrame = MAX_FRAME;
            if (this.padded) {
                i = MtProxyProbe.getInt(plain(4), 0) & ConnectionsManager.DEFAULT_DATACENTER_ID;
            } else {
                i = (plain(1)[0] & Byte.MAX_VALUE) * 4;
            }
            this.packets += 2;
            return (i <= 0 || i > maxFrame) ? new byte[0] : plain(i);
        }
    }

    private static long now() {
        return System.nanoTime() / 1000000;
    }

    private static int since(long nano) {
        return (int) Math.max(1L, ((System.nanoTime() - nano) + 500000) / 1000000);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static int remaining(long deadline) throws SocketTimeoutException {
        long jNow = deadline - now();
        if (jNow > 0) {
            return (int) jNow;
        }
        throw new SocketTimeoutException();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static void putInt(byte[] b, int at, int v) {
        for (int i = 0; i < 4; i++) {
            b[at + i] = (byte) (v >> (i * 8));
        }
    }

    private static void putLong(byte[] b, int at, long v) {
        for (int i = 0; i < 8; i++) {
            b[at + i] = (byte) (v >> (i * 8));
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static int getInt(byte[] b, int at) {
        return ((b[at + 3] & 255) << 24) | (b[at] & 255) | ((b[at + 1] & 255) << 8) | ((b[at + 2] & 255) << 16);
    }
}
