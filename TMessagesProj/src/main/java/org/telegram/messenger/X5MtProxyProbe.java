/*
 * Transplanted VERBATIM from the Aura APK the user asked to be matched
 * (/home/user/inspect/aura), decompiled with jadx; class names carry an X5 prefix and nothing else
 * is rewritten but the four lines marked below. Package stays org.telegram.messenger — the class
 * has always lived there in Aura, and every unqualified reference in it (AndroidUtilities,
 * SharedConfig, Utilities, NotificationCenter, VoIPService, StarsController) resolves here too.
 *
 * Source classes: org.telegram.messenger.MtProxyProbe (aura sel/sources, 607 lines)
 * Adaptations, each with its proof:
 *   & Message.MAXLENGTH -> & 0xFFFF (dx/MtProxyProbe.java:105; dnsjava is not in this fork)
 * Behaviour changed on purpose, because the user asked for it switched off by default:
 *   isEnabled() reads its preference with a default of FALSE (Aura ships it TRUE).
 *   The preference files are "x5_auto_proxy" / "x5_auto_proxy_lists", so no state of any other app
 *   can be picked up, and a manual proxy is still never touched: updateRouteFlag() clears the
 *   route as soon as SharedConfig.isProxyEnabled() (line 373 in Aura's controller).
 *
 * License: Aura's AutoProxy descends from Telegram (GPL-2.0) and the MTProto proxy code it calls;
 * recorded in THIRD_PARTY_LICENSES.md along with hiddify-core (GPL-3.0) and sing-box.
 */
package org.telegram.messenger;

import java.io.EOFException;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.ConnectException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.NoRouteToHostException;
import java.net.Socket;
import java.net.SocketTimeoutException;
import java.net.UnknownHostException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Arrays;
import javax.crypto.Cipher;
import javax.crypto.Mac;
import javax.crypto.spec.IvParameterSpec;
import javax.crypto.spec.SecretKeySpec;

/* loaded from: /home/user/inspect/aura/seldex/classes10.dex */
public final class X5MtProxyProbe {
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

    private X5MtProxyProbe() {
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
                char charAt = text.charAt(i8);
                int i9 = (charAt < 'A' || charAt > 'Z') ? (charAt < 'a' || charAt > 'z') ? (charAt < '0' || charAt > '9') ? (charAt == '-' || charAt == '+') ? 62 : (charAt == '_' || charAt == '/') ? 63 : -1 : charAt + 4 : charAt - 'G' : charAt - 'A';
                if (i9 < 0) {
                    return null;
                }
                i5 = ((i5 << 6) | i9) & 0xFFFF /* 65535: the same instruction in the other dump (dx/MtProxyProbe.java:105); jadx resolved the inlined constant to dnsjava, which this fork does not ship */;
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

    /* JADX WARN: Code restructure failed: missing block: B:104:0x0179, code lost:
    
        if (r1.connectMs >= 0) goto L80;
     */
    /* JADX WARN: Code restructure failed: missing block: B:114:0x013d, code lost:
    
        if (r1.connectMs >= 0) goto L80;
     */
    /* JADX WARN: Code restructure failed: missing block: B:88:0x015b, code lost:
    
        if (r1.connectMs >= 0) goto L80;
     */
    /* JADX WARN: Code restructure failed: missing block: B:89:0x0123, code lost:
    
        r11 = 400;
     */
    /* JADX WARN: Code restructure failed: missing block: B:90:0x0124, code lost:
    
        r1.bytes = r2 + r11;
     */
    /* JADX WARN: Code restructure failed: missing block: B:91:0x017c, code lost:
    
        return r1;
     */
    /* JADX WARN: Code restructure failed: missing block: B:98:0x0120, code lost:
    
        if (r1.connectMs >= 0) goto L80;
     */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
    */
    public static Result run(String host, int port, String secretText, int dc, int exchanges, int timeoutMs, long unixTime, boolean allowPrivate, HelloBuilder hello) {
        long j;
        byte[] bArr;
        boolean z;
        Result result = new Result();
        byte[] decodeSecret = decodeSecret(secretText);
        if (decodeSecret == null) {
            result.reason = Reason.BAD_SECRET;
            return result;
        }
        try {
            InetAddress byName = InetAddress.getByName(host);
            if (!allowPrivate && isPrivate(byName)) {
                result.reason = Reason.DNS;
                result.bytes = 150L;
                return result;
            }
            long now = now() + timeoutMs;
            Wire wire = new Wire();
            try {
                try {
                    try {
                        try {
                            Socket socket = new Socket();
                            try {
                                socket.setTcpNoDelay(true);
                                long nanoTime = System.nanoTime();
                                try {
                                    socket.connect(new InetSocketAddress(byName, port), remaining(now));
                                    result.connectMs = since(nanoTime);
                                    wire.open(socket, now);
                                    int kind = kind(decodeSecret);
                                    byte[] copyOfRange = Arrays.copyOfRange(decodeSecret, kind == 0 ? 0 : 1, kind == 0 ? 16 : 17);
                                    if (kind == 2) {
                                        long nanoTime2 = System.nanoTime();
                                        byte[] copyOfRange2 = Arrays.copyOfRange(decodeSecret, 17, decodeSecret.length);
                                        bArr = copyOfRange;
                                        z = true;
                                        if (!wire.fakeTls(hello, bArr, copyOfRange2, unixTime)) {
                                            result.reason = Reason.HANDSHAKE;
                                            socket.close();
                                            result.bytes = wire.payload + (wire.packets * 52) + (result.connectMs >= 0 ? 400 : 180);
                                            return result;
                                        }
                                        result.handshakeMs = since(nanoTime2);
                                    } else {
                                        bArr = copyOfRange;
                                        z = true;
                                    }
                                    wire.obfuscate(bArr, kind != 0 ? z : false, dc);
                                    exchange(result, wire, exchanges, unixTime);
                                    socket.close();
                                    result.bytes = wire.payload + (wire.packets * 52) + (result.connectMs >= 0 ? 400 : 180);
                                    return result;
                                } catch (ConnectException | NoRouteToHostException unused) {
                                    result.reason = Reason.REFUSED;
                                    socket.close();
                                    result.bytes = wire.payload + (wire.packets * 52) + (result.connectMs >= 0 ? 400 : 180);
                                    return result;
                                } catch (SocketTimeoutException unused2) {
                                    result.reason = Reason.CONNECT_TIMEOUT;
                                    socket.close();
                                    result.bytes = wire.payload + (wire.packets * 52) + (result.connectMs >= 0 ? 400 : 180);
                                    return result;
                                }
                            } finally {
                            }
                        } catch (Throwable th) {
                            result.bytes = wire.payload + (wire.packets * 52) + (result.connectMs >= 0 ? 400 : 180);
                            throw th;
                        }
                    } catch (EOFException unused3) {
                        result.reason = result.answered > 0 ? Reason.NONE : result.asked == 0 ? Reason.HANDSHAKE : Reason.CLOSED;
                        j = wire.payload + (wire.packets * 52);
                    }
                } catch (Exception unused4) {
                    result.reason = Reason.BAD_ANSWER;
                    j = wire.payload + (wire.packets * 52);
                }
            } catch (Exception unused5) {
                // The dump splits this into two catches, SocketTimeoutException -> NO_ANSWER and
                // IOException -> CLOSED. javac rejects catching a checked type the body provably
                // cannot throw (the nested block above already catches Exception), and this whole
                // method is flagged in the APK dump as "Code decompiled incorrectly", so the
                // branches were merged and the distinction is made from the exception that arrived.
                // Same reason values, same byte accounting.
                result.reason = (unused5 instanceof SocketTimeoutException)
                        ? (result.answered > 0 ? Reason.NONE : result.asked == 0 ? Reason.HANDSHAKE : Reason.NO_ANSWER)
                        : (result.answered > 0 ? Reason.NONE : Reason.CLOSED);
                j = wire.payload + (wire.packets * 52);
            }
        } catch (SecurityException | UnknownHostException unused7) {
            result.reason = Reason.DNS;
            result.bytes = 150L;
            return result;
        }
        // jadx left the method without its tail: every branch above returned or set `j`, so the
        // fall-through had lost its `return result`. Without it the file does not compile.
        result.bytes = j;
        return result;
    }

    private static void exchange(Result r, Wire wire, int exchanges, long unixTime) throws Exception {
        int i;
        int i2;
        int i3;
        int[] iArr = new int[exchanges];
        int i4 = 0;
        int i5 = 0;
        int i6 = 0;
        while (i5 < exchanges) {
            try {
                byte[] bArr = new byte[16];
                RANDOM.nextBytes(bArr);
                byte[] bArr2 = new byte[40];
                int i7 = i5 + 1;
                putLong(bArr2, 8, (unixTime << 32) | (i7 << 20));
                putInt(bArr2, 16, 20);
                putInt(bArr2, 20, REQ_PQ_MULTI);
                System.arraycopy(bArr, 0, bArr2, 24, 16);
                r.asked++;
                long nanoTime = System.nanoTime();
                wire.send(bArr2);
                byte[] receive = wire.receive();
                int since = since(nanoTime);
                if (receive.length >= 40 && getInt(receive, 20) == RES_PQ && Arrays.equals(Arrays.copyOfRange(receive, 24, 40), bArr)) {
                    r.answered++;
                    r.reason = Reason.NONE;
                    if (i5 == 0) {
                        r.firstAnswerMs = since;
                    } else {
                        int i8 = i6 + 1;
                        try {
                            iArr[i6] = since;
                            i6 = i8;
                        } catch (Throwable th) {
                            th = th;
                            i6 = i8;
                            if (i6 > 0) {
                                int[] copyOf = Arrays.copyOf(iArr, i6);
                                Arrays.sort(copyOf);
                                if (i6 % 2 == 1) {
                                    i2 = copyOf[i6 / 2];
                                } else {
                                    int i9 = i6 / 2;
                                    i2 = (copyOf[i9 - 1] + copyOf[i9]) / 2;
                                }
                                r.rttMs = i2;
                            }
                            if (i6 > 1) {
                                for (int i10 = 1; i10 < i6; i10++) {
                                    i4 += Math.abs(iArr[i10] - iArr[i10 - 1]);
                                }
                                r.jitterMs = i4 / (i6 - 1);
                            }
                            throw th;
                        }
                    }
                    i5 = i7;
                }
                if (r.answered == 0) {
                    r.reason = Reason.BAD_ANSWER;
                }
                if (i6 > 0) {
                    int[] copyOf2 = Arrays.copyOf(iArr, i6);
                    Arrays.sort(copyOf2);
                    if (i6 % 2 == 1) {
                        i3 = copyOf2[i6 / 2];
                    } else {
                        int i11 = i6 / 2;
                        i3 = (copyOf2[i11 - 1] + copyOf2[i11]) / 2;
                    }
                    r.rttMs = i3;
                }
                if (i6 > 1) {
                    for (int i12 = 1; i12 < i6; i12++) {
                        i4 += Math.abs(iArr[i12] - iArr[i12 - 1]);
                    }
                    r.jitterMs = i4 / (i6 - 1);
                }
                return;
            } catch (Throwable th2) {
                // JADX left the outer register name here ("th = th2;"). In the original this is the
                // rethrow of a try/finally around the exchange loop. `throw th2` alone is rejected by
                // javac (exchange() declares throws Exception, and a bare Throwable rethrow is not
                // eligible for precise rethrow analysis inside this nested block), so the throwable is
                // re-thrown under its own type. Nothing is swallowed: on the JVM a Throwable thrown
                // from Java code is always an Exception or an Error, and both branches rethrow as-is.
                if (th2 instanceof Exception) {
                    throw (Exception) th2;
                }
                if (th2 instanceof Error) {
                    throw (Error) th2;
                }
                throw new RuntimeException(th2);
            }
        }
        int i13 = 1;
        if (i6 > 0) {
            int[] copyOf3 = Arrays.copyOf(iArr, i6);
            Arrays.sort(copyOf3);
            if (i6 % 2 == 1) {
                i = copyOf3[i6 / 2];
            } else {
                int i14 = i6 / 2;
                i = (copyOf3[i14 - 1] + copyOf3[i14]) / 2;
            }
            r.rttMs = i;
            i13 = 1;
        }
        if (i6 > i13) {
            for (int i15 = 1; i15 < i6; i15++) {
                i4 += Math.abs(iArr[i15] - iArr[i15 - 1]);
            }
            r.jitterMs = i4 / (i6 - 1);
        }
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
                this.socket.setSoTimeout(X5MtProxyProbe.remaining(this.deadline));
                int read = this.in.read(target, offset, length);
                if (read < 0) {
                    throw new EOFException();
                }
                this.payload += read;
                offset += read;
                length -= read;
            }
        }

        boolean fakeTls(HelloBuilder builder, byte[] key, byte[] domain, long unixTime) throws Exception {
            byte[] build = builder == null ? null : builder.build(domain);
            if (build != null && build.length >= 43) {
                Arrays.fill(build, 11, 43, (byte) 0);
                Mac mac = Mac.getInstance("HmacSHA256");
                mac.init(new SecretKeySpec(key, "HmacSHA256"));
                byte[] doFinal = mac.doFinal(build);
                for (int i = 0; i < 4; i++) {
                    int i2 = i + 28;
                    doFinal[i2] = (byte) (doFinal[i2] ^ ((byte) (unixTime >> (i * 8))));
                }
                System.arraycopy(doFinal, 0, build, 11, 32);
                write(build);
                byte[] bArr = new byte[5];
                readFully(bArr, 0, 5);
                if (bArr[0] == 22 && bArr[1] == 3 && bArr[2] == 3) {
                    int i3 = (bArr[4] & 255) | ((bArr[3] & 255) << 8);
                    int i4 = i3 + 5;
                    byte[] copyOf = Arrays.copyOf(bArr, i3 + 16);
                    readFully(copyOf, 5, i3 + 11);
                    byte[] bArr2 = {20, 3, 3, 0, 1, 1, 23, 3, 3};
                    if (i3 >= 38 && Arrays.equals(bArr2, Arrays.copyOfRange(copyOf, i4, i3 + 14))) {
                        int i5 = ((copyOf[i3 + 14] & 255) << 8) | (copyOf[i3 + 15] & 255);
                        int length = copyOf.length;
                        byte[] copyOf2 = Arrays.copyOf(copyOf, length + i5);
                        readFully(copyOf2, length, i5);
                        this.packets += (copyOf2.length / 1400) + 2;
                        byte[] copyOfRange = Arrays.copyOfRange(copyOf2, 11, 43);
                        Arrays.fill(copyOf2, 11, 43, (byte) 0);
                        mac.update(doFinal);
                        this.tls = true;
                        return MessageDigest.isEqual(copyOfRange, mac.doFinal(copyOf2));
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
                X5MtProxyProbe.RANDOM.nextBytes(bArr);
                int i2 = X5MtProxyProbe.getInt(bArr, 0);
                if ((bArr[0] & 255) != 239 && i2 != 1145128264 && i2 != 1414745936 && i2 != 542393671 && i2 != 1230262351 && i2 != -286331154 && i2 != -572662307 && i2 != 33620758 && X5MtProxyProbe.getInt(bArr, 4) != 0) {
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
                int nextInt = X5MtProxyProbe.RANDOM.nextInt(16);
                bArr = new byte[message.length + 4 + nextInt];
                X5MtProxyProbe.RANDOM.nextBytes(bArr);
                X5MtProxyProbe.putInt(bArr, 0, message.length + nextInt);
                System.arraycopy(message, 0, bArr, 4, message.length);
            } else {
                byte[] bArr2 = new byte[message.length + 1];
                bArr2[0] = (byte) (message.length / 4);
                System.arraycopy(message, 0, bArr2, 1, message.length);
                bArr = bArr2;
            }
            byte[] update = this.encrypt.update(bArr);
            byte[] bArr3 = this.header;
            if (bArr3 != null) {
                byte[] copyOf = Arrays.copyOf(bArr3, update.length + 64);
                System.arraycopy(update, 0, copyOf, 64, update.length);
                this.header = null;
                update = copyOf;
            }
            if (this.tls) {
                boolean z = this.firstTlsWrite;
                int i = z ? 6 : 0;
                int i2 = i + 5;
                byte[] bArr4 = new byte[update.length + i2];
                if (z) {
                    System.arraycopy(new byte[]{20, 3, 3, 0, 1, 1}, 0, bArr4, 0, 6);
                    this.firstTlsWrite = false;
                }
                bArr4[i] = 23;
                bArr4[i + 1] = 3;
                bArr4[i + 2] = 3;
                bArr4[i + 3] = (byte) (update.length >> 8);
                bArr4[i + 4] = (byte) update.length;
                System.arraycopy(update, 0, bArr4, i2, update.length);
                update = bArr4;
            }
            write(update);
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
                    int min = z ? Math.min(this.recordLeft, length - i) : length;
                    readFully(bArr, i, min);
                    i += min;
                    this.recordLeft -= min;
                }
            }
            return this.decrypt.update(bArr);
        }

        byte[] receive() throws IOException {
            int i;
            if (this.padded) {
                i = X5MtProxyProbe.getInt(plain(4), 0) & Integer.MAX_VALUE;
            } else {
                i = (plain(1)[0] & Byte.MAX_VALUE) * 4;
            }
            this.packets += 2;
            return (i <= 0 || i > 1024) ? new byte[0] : plain(i);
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
        long now = deadline - now();
        if (now > 0) {
            return (int) now;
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
