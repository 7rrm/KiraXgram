package org.telegram.messenger;
import org.telegram.tgnet.TLRPC;
public final class MessageObject {
    public int currentAccount;
    public TLRPC.Message messageOwner;
    public boolean forceExpired, out, secret, photo, video, voice, round;
    public boolean isOut() { return out; }
    public boolean isSecretMedia() { return secret; }
    public boolean isPhoto() { return photo; }
    public boolean isVideo() { return video; }
    public boolean isVoice() { return voice; }
    public boolean isRoundVideo() { return round; }
}
