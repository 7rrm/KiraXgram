/* Cherrygram 2022-2026, github.com/arsLan4k1390 and contributors.
 * Reconstructed from APK class ଔ$ະ for KiraXgram. GPL-3.0-or-later.
 * See ADDITIONAL_TERMS.md and docs/recovery/controller-dependencies.md.
 */
package uz.unnarsx.cherrygram.camera;

import androidx.annotation.NonNull;
import androidx.camera.core.ImageCapture;
import androidx.camera.core.ImageCaptureException;
import androidx.camera.core.ImageProxy;
import androidx.camera.core.impl.utils.Exif;
import androidx.camera.core.internal.compat.workaround.ExifRotationAvailability;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.FileLog;
import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.util.function.BooleanSupplier;

/** The image callback omitted by a classes6-only decompilation.
 * Completion is posted to UI; cleanup runs on the capture callback thread.
 * A capture-request error runs cleanup only, as in the original APK.
 */
public final class CameraXImageCaptureCallback extends ImageCapture.OnImageCapturedCallback {
    private final File output;
    private final BooleanSupplier frontFace;
    private final Runnable cleanup;
    private final Runnable completion;

    public CameraXImageCaptureCallback(File output, BooleanSupplier frontFace, Runnable cleanup, Runnable completion) {
        this.output = output;
        this.frontFace = frontFace;
        this.cleanup = cleanup;
        this.completion = completion;
    }

    @Override
    public void onCaptureSuccess(@NonNull ImageProxy imageProxy) {
        try {
            try (ImageProxy image = imageProxy) {
                int rotation = image.getImageInfo().getRotationDegrees();
                Exif sourceExif = null;
                try {
                    if (new ExifRotationAvailability().shouldUseExifOrientation(image)) {
                        ByteBuffer buffer = image.getPlanes()[0].getBuffer();
                        buffer.rewind();
                        byte[] bytes = new byte[buffer.remaining()];
                        buffer.get(bytes);
                        sourceExif = Exif.createFromInputStream(new ByteArrayInputStream(bytes));
                    }
                } catch (Throwable error) {
                    FileLog.e(error);
                }
                boolean flipFront = frontFace.getAsBoolean();
                int flip = JpegImageUtils.FLIP_NORMAL;
                if (flipFront && (rotation == 90 || rotation == 270)) flip = JpegImageUtils.FLIP_Y;
                else if (flipFront && (rotation == 0 || rotation == 180)) flip = JpegImageUtils.FLIP_X;
                byte[] jpeg = JpegImageUtils.imageToJpegByteArray(image, flip);
                try (FileOutputStream stream = new FileOutputStream(output)) {
                    stream.write(jpeg);
                }
                try {
                    Exif targetExif = Exif.createFromFile(output);
                    targetExif.attachTimestamp();
                    if (sourceExif != null) targetExif.setOrientation(sourceExif.getOrientation());
                    else targetExif.rotate(rotation);
                    targetExif.save();
                } catch (Throwable error) {
                    FileLog.e(error);
                }
            }
        } catch (IOException | JpegImageUtils.CodecFailedException error) {
            FileLog.e(error);
        } finally {
            if (cleanup != null) cleanup.run();
            if (completion != null) AndroidUtilities.runOnUIThread(completion);
        }
    }

    @Override
    public void onError(@NonNull ImageCaptureException error) {
        FileLog.e(error);
        if (cleanup != null) cleanup.run();
    }
}
