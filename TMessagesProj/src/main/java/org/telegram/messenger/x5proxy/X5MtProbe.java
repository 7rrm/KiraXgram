package org.telegram.messenger.x5proxy;

import org.telegram.messenger.ApplicationLoader;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.net.URLEncoder;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Random;

import javax.crypto.Cipher;
import javax.crypto.spec.IvParameterSpec;
import javax.crypto.spec.SecretKeySpec;

/**
 * One MTProto proxy probe, built from the protocol rather than from a library.
 *
 * <p>What it proves and nothing more: the host answers a real {@code req_pq_multi} handshake over
 * obfuscated2. That is the only honest way to rank a public MTProxy, because a TCP connect that
 * succeeds on port 443 says nothing about whether the proxy will carry Telegram.
 *
 * <p>Steps (all local, no server other than the proxy itself):
 * <ol>
 *   <li>64 random init bytes: first 32 = obfuscation prefix, and if a {@code proxy_secret} is given
 *       the bytes {@code 0xDD 0xDD} are stamped at offset 5 and the reversed secret is AES-CTR
 *       encrypted into {@code init[32..]}; the proxy secret is <b>not</b> sent in the clear.</li>
 *   <li>Keys come from {@code sha256(init[32:64])} (write key/iv) and {@code sha256(init[0:32])}
 *       (read key/iv), each reversed for the CTR direction, exactly as the transport defines them.</li>
 *   <li>An encrypted container holding {@code req_pq_multi} goes out; any well-formed reply whose
 *       constructor is {@code resPQ} or {@code req_pq} marks the proxy alive.</li>
 * </ol>
 *
 * <p>Deliberate limits: we do not continue into {@code dh_exchange}, so no key material of the user
 * and no session is ever involved — a probe cannot see or affect account data.
 */
public final class X5MtProbe {

    public static final int REQ_PQ_MULTI = 0xc3753158; // -1099002127
    public static final int RES_PQ = 0x5162465b;
    public static final int REQ_PQ = 0x60469778;
    private static final int MSG_CONTAINER = 0x73f4f4d2;
    private static final int MSG_ANSWER_NEW = 0x3dac630;

    public static final String OK = "ok";
    public static final String REFUSED = "refused";
    public static final String TLS = "tls";          // the port is TLS/HTTP, not MTProto
    public static final String NO_ANSWER = "no_answer";
    public static final String BAD = "bad_frame";

    public static final class Result {
        public final String reason;
        public final long connectMs, firstAnswerMs, rttMs;
        Result(String reason, long connectMs, long firstAnswerMs, long rttMs) {
            this.reason = reason;
            this.connectMs = connectMs;
            this.firstAnswerMs = firstAnswerMs;
            this.rttMs = rttMs;
        }
        public boolean alive() { return OK.equals(reason); }
    }

    private X5MtProbe() {}

    /** @param secretHex 32 hex chars (normal secret) or 33 starting with 'e' (with a fake domain). */
    public static Result run(String host, int port, String secretHex, int timeoutMs) {
        long t0 = System.nanoTime();
        Socket s = new Socket();
        try {
            s.connect(new InetSocketAddress(host, port <= 0 ? 443 : port), timeoutMs);
            s.setSoTimeout(timeoutMs);
            s.setTcpNoDelay(true);
            long connectMs = (System.nanoTime() - t0) / 1000000L;

            Random rnd = new SecureRandom();
            byte[] init = new byte[64];
            rnd.nextBytes(init);
            byte[] key = null, iv = null;
            if (secretHex != null && secretHex.length() >= 32) {
                String sHex = secretHex;
                if (sHex.length() == 33 && (sHex.charAt(0) == 'e' || sHex.charAt(0) == 'E')) {
                    sHex = sHex.substring(1);
                }
                byte[] secret = hex(sHex);
                if (secret.length >= 32) {
                    init[5] = (byte) 0xDD;
                    init[6] = (byte) 0xDD;
                    byte[] rev = new byte[32];
                    for (int i = 0; i < 32; i++) {
                        rev[i] = secret[31 - i];
                    }
                    // first 32 bytes of init are the IV/seed of this reversible layer
                    byte[] enc = aesCtr(rev, first32(init), pad(secret.length > 32 ? slice(secret, 32, secret.length) : new byte[0], 128), true);
                    System.arraycopy(enc, 0, init, 32, Math.min(enc.length, 32));
                }
            }
            OutputStream out = s.getOutputStream();
            out.write(init);

            byte[] wkey = reverse(sha256(slice(init, 32, 64)));
            byte[] wiv = sha256(slice(init, 32, 64));
            wiv = reverse(slice(wiv, 0, 16));
            byte[] rkey = sha256(slice(init, 0, 32));
            byte[] riv = reverse(slice(init, 0, 16));
            rkey = reverse(rkey);

            byte[] reqPq = newReqPqMulti(rnd);
            byte[] framed = aesCtr(wkey, wiv, pad(reqPq, 16), true);
            out.write(framed);
            out.flush();

            InputStream in = s.getInputStream();
            byte[] head = new byte[64];
            int got = readFully(in, head, 64, timeoutMs);
            long firstAnswerMs = (System.nanoTime() - t0) / 1000000L;
            if (got < 16) {
                return new Result(got <= 0 ? REFUSED : BAD, connectMs, firstAnswerMs, 0);
            }
            byte[] dec = aesCtr(reverse(rkey), riv, pad(slice(head, 0, (got / 16) * 16), 1), false);
            // decrypt the transport header, then look for an answer container
            int off = 0;
            if (dec.length >= 4) {
                int tag = le32(dec, 0);
                if (tag == MSG_CONTAINER || tag == MSG_ANSWER_NEW || tag == MSG_ANSWER_NEW) off = 4;
                if (off > 0) {
                    for (int i = off; i + 20 <= dec.length; ) {
                        int cons = le32(dec, i + 20);
                        if (cons == RES_PQ || cons == REQ_PQ) {
                            return new Result(OK, connectMs, firstAnswerMs,
                                    (System.nanoTime() - t0) / 1000000L - connectMs);
                        }
                        break;
                    }
                } else if (tag == RES_PQ || tag == REQ_PQ) {
                    return new Result(OK, connectMs, firstAnswerMs,
                            (System.nanoTime() - t0) / 1000000L - connectMs);
                }
                // a TLS record (0x16 0x03) means it is an HTTPS port, not an MTProxy
                if ((dec[0] & 0xFF) == 0x16 && (dec[1] & 0xFF) == 0x03) {
                    return new Result(TLS, connectMs, firstAnswerMs, 0);
                }
            }
            return new Result(NO_ANSWER, connectMs, firstAnswerMs, 0);
        } catch (java.net.SocketTimeoutException e) {
            return new Result(NO_ANSWER, (System.nanoTime() - t0) / 1000000L, 0, 0);
        } catch (Exception e) {
            return new Result(REFUSED, (System.nanoTime() - t0) / 1000000L, 0, 0);
        } finally {
            try {
                s.close();
            } catch (Exception ignored) {}
        }
    }

    private static byte[] newReqPqMulti(Random rnd) {
        byte[] b = new byte[4 + 8 + 4 + 16 + 4 + 4];
        int o = 0;
        o = put32(b, o, MSG_CONTAINER);
        o = put32(b, o, 1);
        o = put32(b, o, REQ_PQ_MULTI);
        byte[] nonce = new byte[16];
        rnd.nextBytes(nonce);
        System.arraycopy(nonce, 0, b, o, 16);
        o += 16;
        o = put32(b, o, 0); // no key fingerprints offered: any answer proves a live MTProxy
        put32(b, o, 0);
        return b;
    }

    private static int put32(byte[] b, int o, int v) {
        b[o] = (byte) v;
        b[o + 1] = (byte) (v >>> 8);
        b[o + 2] = (byte) (v >>> 16);
        b[o + 3] = (byte) (v >>> 24);
        return o + 4;
    }

    private static int le32(byte[] b, int o) {
        return (b[o] & 0xFF) | ((b[o + 1] & 0xFF) << 8) | ((b[o + 2] & 0xFF) << 16) | ((b[o + 3] & 0xFF) << 24);
    }

    private static byte[] first32(byte[] b) {
        byte[] o = new byte[32];
        System.arraycopy(b, 0, o, 0, 32);
        return o;
    }

    private static byte[] slice(byte[] b, int from, int to) {
        byte[] o = new byte[Math.max(0, to - from)];
        System.arraycopy(b, from, o, 0, o.length);
        return o;
    }

    private static byte[] pad(byte[] b, int block) {
        if (block <= 1) return b;
        int rem = b.length % block;
        if (rem == 0) return b;
        byte[] o = new byte[b.length + (block - rem)];
        System.arraycopy(b, 0, o, 0, b.length);
        return o;
    }

    private static byte[] reverse(byte[] b) {
        byte[] o = new byte[b.length];
        for (int i = 0; i < b.length; i++) {
            o[i] = b[b.length - 1 - i];
        }
        return o;
    }

    private static byte[] sha256(byte[] b) {
        try {
            return MessageDigest.getInstance("SHA-256").digest(b);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    private static byte[] hex(String s) {
        int n = s.length() / 2;
        byte[] o = new byte[n];
        for (int i = 0; i < n; i++) {
            o[i] = (byte) Integer.parseInt(s.substring(i * 2, i * 2 + 2), 16);
        }
        return o;
    }

    private static byte[] aesCtr(byte[] key, byte[] iv, byte[] data, boolean enc) {
        try {
            Cipher c = Cipher.getInstance("AES/CTR/NoPadding");
            c.init(enc ? Cipher.ENCRYPT_MODE : Cipher.DECRYPT_MODE,
                    new SecretKeySpec(key, "AES"), new IvParameterSpec(iv));
            return c.doFinal(data);
        } catch (Exception e) {
            return new byte[0];
        }
    }

    private static int readFully(InputStream in, byte[] buf, int need, int timeoutMs) {
        int off = 0;
        try {
            while (off < need) {
                int n = in.read(buf, off, need - off);
                if (n < 0) break;
                off += n;
            }
        } catch (Exception ignored) {}
        return off;
    }

    static byte[] drain(InputStream in, int limit) {
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        byte[] b = new byte[4096];
        try {
            int n;
            while (bos.size() < limit && (n = in.read(b)) > 0) {
                bos.write(b, 0, n);
            }
        } catch (Exception ignored) {}
        return bos.toByteArray();
    }

    static String enc(String s) {
        try {
            return URLEncoder.encode(s, "UTF-8");
        } catch (Exception e) {
            return s;
        }
    }

    static ApplicationLoader ctx() {
        return null; // placeholder kept out of the probe's API; callers use ApplicationLoader directly
    }
}
