package uz.unnarsx.cherrygram.profile;
import java.nio.*;
public final class CGProfileMusicBeatTest {
    static int checks;
    static void check(boolean value, String message) { checks++; if (!value) throw new AssertionError(message); }
    public static void main(String[] args) {
        CGProfileMusicBeat beat = new CGProfileMusicBeat();
        check(beat.consume(ByteBuffer.allocate(8)) == -1f, "unconfigured");
        check(!CGProfileMusicBeat.hasListeners(), "empty listeners");
        float[] last = {-1}; int[] calls = {0};
        CGProfileMusicBeat.Listener listener = value -> { last[0] = value; calls[0]++; };
        CGProfileMusicBeat.addListener(listener); CGProfileMusicBeat.addListener(listener);
        CGProfileMusicBeat.dispatch(2f);
        check(last[0] == 1f && calls[0] == 1, "clamped and deduplicated");
        CGProfileMusicBeat.dispatch(Float.NaN); check(last[0] == 0f, "NaN dispatch");
        CGProfileMusicBeat.dispatch(Float.NEGATIVE_INFINITY); check(last[0] == 0f, "infinity dispatch");
        CGProfileMusicBeat.removeListener(listener); check(!CGProfileMusicBeat.hasListeners(), "removed");
        for (int encoding : new int[]{2,3,4,21,22}) {
            int bytes = encoding == 2 ? 2 : encoding == 3 ? 1 : encoding == 21 ? 3 : 4;
            beat.configure(48000, 2, encoding);
            ByteBuffer pcm = ByteBuffer.allocate(48000 * 2 * bytes).order(ByteOrder.LITTLE_ENDIAN);
            if (encoding == 3) for (int i = 0; i < pcm.capacity(); i++) pcm.put(i, (byte)128);
            pcm.position(bytes * 2); pcm.limit(pcm.capacity() - 1);
            int position = pcm.position(), limit = pcm.limit();
            check(beat.consume(pcm) == 0f, "silence encoding " + encoding);
            check(pcm.position() == position && pcm.limit() == limit, "buffer unchanged " + encoding);
        }
        for (int channels : new int[]{0,-1,9}) {
            beat.configure(48000, channels, 2);
            check(beat.consume(ByteBuffer.allocate(200)) == -1f, "invalid channel count");
        }
        beat.configure(48000, 1, 999); check(beat.consume(ByteBuffer.allocate(20)) == -1f, "unsupported encoding");
        beat.configure(48000,1,4);
        ByteBuffer floats = ByteBuffer.allocate(48000 * 4).order(ByteOrder.LITTLE_ENDIAN);
        for (int i=0;i<48000;i++) floats.putFloat(Float.NaN);
        floats.flip(); check(beat.consume(floats)==0f, "nonfinite samples sanitized");
        beat.configure(48000,1,2);
        ByteBuffer signal=ByteBuffer.allocate(48000*2).order(ByteOrder.LITTLE_ENDIAN);
        for(int i=0;i<48000;i++) signal.putShort((short)(30000*Math.sin(2*Math.PI*80*i/48000)));
        signal.flip(); float value=beat.consume(signal);
        check(Float.isFinite(value) && value > 0f && value <= 1f, "bass signal yields bounded beat");
        check(CGProfileMusicBeat.DISPATCH_DELAY_MS==500L,"verified dispatch delay");
        System.out.println("PASS " + checks + " music-beat assertions");
    }
}
