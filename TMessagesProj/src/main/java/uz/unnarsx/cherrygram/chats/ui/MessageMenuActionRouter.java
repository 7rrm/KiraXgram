/*
 * Cherrygram for Android — original work by github.com/arsLan4k1390 and contributors.
 * KiraXgram adaptation from APK nw5$ᾀ dispatch methods. See LICENSE and APK_RECOVERY.md.
 */
package uz.unnarsx.cherrygram.chats.ui;

/** Defers an action until dismissal, then resolves the live cell and delegate again.
 * Never dispatches to the stale clone or recursively to its own menu bridge.
 */
final class MessageMenuActionRouter<C, D> {
    interface Host<C, D> {
        boolean isMenuShowing();
        void runAfterMenuClosed(Runnable action);
        void closeMenu();
        C findCell(int messageId);
        D getDelegate(C cell);
    }

    interface Action<C, D> {
        void run(C cell, D delegate);
    }

    private final Host<C, D> host;
    private final D menuDelegate;

    MessageMenuActionRouter(Host<C, D> host, D menuDelegate) {
        this.host = host;
        this.menuDelegate = menuDelegate;
    }

    void dispatch(int messageId, Action<C, D> action) {
        Runnable resolvedAction = () -> {
            C cell = host.findCell(messageId);
            if (cell == null) return;
            D delegate = host.getDelegate(cell);
            if (delegate == null || delegate == menuDelegate) return;
            action.run(cell, delegate);
        };
        if (!host.isMenuShowing()) {
            resolvedAction.run();
        } else {
            // Queue BEFORE closeMenu: dismissal may complete synchronously.
            host.runAfterMenuClosed(resolvedAction);
            host.closeMenu();
        }
    }
}
