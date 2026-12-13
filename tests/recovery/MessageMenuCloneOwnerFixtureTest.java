package uz.unnarsx.cherrygram.chats.ui;
import org.telegram.ui.ChatActivity;
/** Owner wiring checks against LOCAL collaborator fixtures, not Android rendering. */
public final class MessageMenuCloneOwnerFixtureTest {
    static int checks;
    static void check(boolean b) {
        checks++;
        if (!b) throw new AssertionError("clone owner assertion "+checks);
    }
    public static void main(String[] args) {
        boolean[] selection={false};
        MessageMenuCloneOwner owner=new MessageMenuCloneOwner(new ChatActivity(),()->selection[0],
                Runnable::run, duration->duration, message->false);
        check(owner.getRevealProgress()==1);
        check(owner.getAvatarAlpha()==1);
        check(Float.isNaN(owner.getClipTop()));
        check(Float.isNaN(owner.getClipBottom()));
        check(Float.isNaN(owner.getAvatarClipBottom()));
        check(owner.getClipPath()==null);
        check(owner.getSelectionController()==null);
        check(!owner.isSelectionEnabled());
        selection[0]=true;
        check(owner.isSelectionEnabled());
        owner.setClipState(null,true,true,12,300,.25f);
        check(owner.isClippingDisabled());
        check(owner.isAlbumClipped());
        check(owner.getClipTop()==12);
        check(owner.getClipBottom()==300);
        check(owner.getRevealProgress()==.25f);
        owner.setAvatarState(.5f,200,.75f);
        check(owner.getAvatarAlpha()==.5f);
        check(owner.getAvatarClipBottom()==200);
        check(owner.getAvatarClipProgress()==.75f);
        int[] cancelled={0};
        owner.cancelTouch();
        check(cancelled[0]==0);
        owner.setCancelTouch(()->cancelled[0]++);
        owner.cancelTouch();
        check(cancelled[0]==1);
        owner.setCancelTouch(null);
        owner.cancelTouch();
        check(cancelled[0]==1);
        System.out.println("PASS "+checks+" clone-owner FIXTURE assertions (not Android integration)");
    }
}
