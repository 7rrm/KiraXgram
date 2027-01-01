/*
 * This is the source code of AyuGram for Android.
 *
 * We do not and cannot prevent the use of our code,
 * but be respectful and credit the original author.
 *
 * Copyright @Radolyn, 2026
 *
 * Licensed under the GNU GPL v. 3 or later, with the additional terms
 * in ADDITIONAL_TERMS.md at the root of the repository.
 *
 * Ported to X5Gram: only the synchronous document download used by the
 * deleted-message saver is kept; upload/send helpers are omitted.
 */

package com.radolyn.ayugram.utils.seq;

import android.text.TextUtils;

import com.radolyn.ayugram.AyuConfig;
import com.radolyn.ayugram.controllers.AyuAttachments;
import com.radolyn.ayugram.utils.AyuMessageUtils;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.FileLoader;
import org.telegram.messenger.ImageLocation;
import org.telegram.messenger.MessageObject;
import org.telegram.tgnet.TLRPC;

import java.io.File;
import java.util.ArrayList;

public class AyuSequentialUtils {

    private static class DownloadRequest {
        private final MessageObject message;
        private final TLRPC.Document document;
        private final ImageLocation photoLocation;

        private DownloadRequest(MessageObject message, TLRPC.Document document, ImageLocation photoLocation) {
            this.message = message;
            this.document = document;
            this.photoLocation = photoLocation;
        }
    }

    public static void loadDocumentsSync(int currentAccount, ArrayList<MessageObject> toBeDownloaded) {
        if (toBeDownloaded == null || toBeDownloaded.isEmpty()) {
            return;
        }

        var tbd = new ArrayList<MessageObject>();
        var requests = new ArrayList<DownloadRequest>();
        for (var message : toBeDownloaded) {
            if (!AyuMessageUtils.isMediaDownloadable(message, false)) {
                continue;
            }

            var possiblePathStr = AyuAttachments.getInstance(currentAccount).getExistingPath(message, false);
            if (!TextUtils.isEmpty(possiblePathStr)) {
                var possiblePath = new File(possiblePathStr);
                if (possiblePath.exists() && !possiblePath.isDirectory() && possiblePath.length() == AyuMessageUtils.getMessageSize(message)
                        || possiblePathStr.startsWith(AyuConfig.getSavePath())) {
                    continue;
                }
            }

            var doc = AyuMessageUtils.getDocument(message.messageOwner);
            var photo = AyuMessageUtils.getPhoto(message.messageOwner);

            if (doc != null) {
                tbd.add(message);
                requests.add(new DownloadRequest(message, doc, null));
            } else if (photo != null) {
                var size = FileLoader.getClosestPhotoSizeWithSize(photo.sizes, AndroidUtilities.getPhotoSize(true));
                var path = ImageLocation.getForPhoto(size, photo);
                if (path != null) {
                    tbd.add(message);
                    requests.add(new DownloadRequest(message, null, path));
                }
            }
        }

        if (tbd.isEmpty()) {
            return;
        }

        var waiter = new FileDownloadWaiter(currentAccount, tbd);
        waiter.subscribe();

        var fileLoader = FileLoader.getInstance(currentAccount);
        for (var request : requests) {
            AndroidUtilities.runOnUIThread(() -> {
                if (request.document != null) {
                    fileLoader.loadFile(request.document, request.message, FileLoader.PRIORITY_HIGH, 0);
                } else {
                    fileLoader.loadFile(request.photoLocation, request.message, null, FileLoader.PRIORITY_HIGH, 0);
                }
            });
        }

        waiter.await();
    }
}
