package uz.unnarsx.cherrygram.chats.ui;

import org.telegram.messenger.MessageObject;
import org.telegram.ui.ChatActivity;
import org.telegram.ui.Cells.ChatMessageCell;

/** Runs only against LOCAL collaborator fixtures, not on an Android device. */
public final class MessageMenuDelegatePolicyFixtureTest {
    private static int checks;
    private static void check(boolean value) {
        checks++;
        if (!value) throw new AssertionError("delegate policy assertion " + checks);
    }
    public static void main(String[] args) {
        MessageObject message = new MessageObject();
        MessageMenuDelegateBridge bridge = new MessageMenuDelegateBridge(new ChatActivity(), message, null, r -> r.run()) {
            @Override protected void refreshCell(ChatMessageCell cell, boolean update) {
                throw new AssertionError("unexpected refresh");
            }
        };
        check(!bridge.canPerformReply());
        check(!bridge.canToggleRichMessageCheckbox(null));
        check(!bridge.canSaveRichDocument(null));
        final boolean[] allow = {false};
        final int[] calls = {0, 0};
        bridge.setOriginalDelegate(new ChatMessageCell.ChatMessageCellDelegate() {
            @Override public boolean canToggleRichMessageCheckbox(ChatMessageCell cell) {
                calls[0]++;
                return allow[0];
            }
            @Override public boolean canSaveRichDocument(ChatMessageCell cell) {
                calls[1]++;
                return allow[0];
            }
        });
        check(!bridge.canToggleRichMessageCheckbox(null));
        check(!bridge.canSaveRichDocument(null));
        allow[0] = true;
        check(bridge.canToggleRichMessageCheckbox(null));
        check(bridge.canSaveRichDocument(null));
        check(calls[0] == 2 && calls[1] == 2);
        check(!bridge.canPerformReply());
        bridge.setOriginalDelegate(bridge);
        check(!bridge.canToggleRichMessageCheckbox(null));
        check(!bridge.canSaveRichDocument(null));
        System.out.println("PASS " + checks + " delegate-policy FIXTURE assertions (not Android integration)");
    }
}
