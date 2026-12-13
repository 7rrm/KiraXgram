# APK controller nested dependencies — decompiler evidence

Official APK SHA-256: 5c17f529b17e157d7522e875ff671445a90dc73d156f536657d38a6f23c41721.
JADX 1.5.3; input classes.dex + classes6.dex; selected class ଔ.
This excerpt is NOT Gradle source and not proof of compilability.

```java
    public class C3086 extends ImageCapture.OnImageCapturedCallback {

        /* renamed from: ஓ, reason: contains not printable characters */
        public final /* synthetic */ Runnable f20655;

        /* renamed from: ᬕ, reason: contains not printable characters */
        public final /* synthetic */ Runnable f20656;

        /* renamed from: ⷊ, reason: contains not printable characters */
        public final /* synthetic */ C3084 f20657;

        /* renamed from: 㦗, reason: contains not printable characters */
        public final /* synthetic */ File f20658;

        public C3086(C3084 c3084, File file, Runnable runnable, Runnable runnable2) {
            this.f20658 = file;
            this.f20655 = runnable;
            this.f20656 = runnable2;
            this.f20657 = c3084;
        }

        @Override // androidx.camera.core.ImageCapture.OnImageCapturedCallback
        public void onCaptureSuccess(ImageProxy imageProxy) {
            Runnable runnable;
            try {
                try {
                    try {
                        int rotationDegrees = imageProxy.getImageInfo().getRotationDegrees();
                        int i = 0;
                        Exif exifCreateFromInputStream = null;
                        try {
                            if (new ExifRotationAvailability().shouldUseExifOrientation(imageProxy)) {
                                ByteBuffer buffer = imageProxy.getPlanes()[0].getBuffer();
                                buffer.rewind();
                                byte[] bArr = new byte[buffer.remaining()];
                                buffer.get(bArr);
                                exifCreateFromInputStream = Exif.createFromInputStream(new ByteArrayInputStream(bArr));
                            }
                        } catch (Throwable th) {
                            C2941.m21768(th);
                        }
                        if (this.f20657.f20653 && (rotationDegrees == 90 || rotationDegrees == 270)) {
                            i = 1;
                        } else if (this.f20657.f20653 && (rotationDegrees == 0 || rotationDegrees == 180)) {
                            i = 2;
                        }
                        byte[] bArrM18830 = we3.m18830(imageProxy, i);
                        FileOutputStream fileOutputStream = new FileOutputStream(this.f20658);
                        try {
                            fileOutputStream.write(bArrM18830);
                            fileOutputStream.close();
                            try {
                                Exif exifCreateFromFile = Exif.createFromFile(this.f20658);
                                exifCreateFromFile.attachTimestamp();
                                if (exifCreateFromInputStream != null) {
                                    exifCreateFromFile.setOrientation(exifCreateFromInputStream.getOrientation());
                                } else {
                                    exifCreateFromFile.rotate(rotationDegrees);
                                }
                                exifCreateFromFile.save();
                            } catch (Throwable th2) {
                                C2941.m21768(th2);
                            }
                            imageProxy.close();
                            Runnable runnable2 = this.f20655;
                            if (runnable2 != null) {
                                runnable2.run();
                            }
                            runnable = this.f20656;
                            if (runnable == null) {
                                return;
                            }
                        } finally {
                        }
                    } catch (Throwable th3) {
                        if (imageProxy != null) {
                            try {
                                imageProxy.close();
                            } catch (Throwable th4) {
                                th3.addSuppressed(th4);
                            }
                        }
                        throw th3;
                    }
                } catch (IOException | we3.C2372 e) {
                    C2941.m21768(e);
                    Runnable runnable3 = this.f20655;
                    if (runnable3 != null) {
                        runnable3.run();
                    }
                    runnable = this.f20656;
                    if (runnable == null) {
                        return;
                    }
                }
                㔃.㗪(runnable);
            } catch (Throwable th5) {
                Runnable runnable4 = this.f20655;
                if (runnable4 != null) {
                    runnable4.run();
                }
                Runnable runnable5 = this.f20656;
                if (runnable5 != null) {
                    㔃.㗪(runnable5);
                }
                throw th5;
            }
        }

        @Override // androidx.camera.core.ImageCapture.OnImageCapturedCallback
        public void onError(ImageCaptureException imageCaptureException) {
            C2941.m21768(imageCaptureException);
            Runnable runnable = this.f20655;
            if (runnable != null) {
                runnable.run();
            }
        }
    }

    /* renamed from: ଔ$ጚ, reason: contains not printable characters */
    /* loaded from: /home/user/.cache/apk/dex/classes.dex */
    public static class C3087 implements ax3 {

        /* renamed from: ἄ, reason: contains not printable characters */
        public final C0519 f20659;

        public C3087() {
            C0519 c0519 = new C0519(this);
            this.f20659 = c0519;
            c0519.m2187(AbstractC0527.EnumC0532.CREATED);
        }

        /* renamed from: ஓ, reason: contains not printable characters */
        public void m22290() {
            if (m22293()) {
                return;
            }
            try {
                this.f20659.m2187(AbstractC0527.EnumC0532.CREATED);
            } catch (IllegalStateException unused) {
            }
        }

        /* renamed from: ᬕ, reason: contains not printable characters */
        public void m22291() {
            try {
                this.f20659.m2187(AbstractC0527.EnumC0532.RESUMED);
            } catch (IllegalStateException unused) {
            }
        }

        @Override // defpackage.ax3
        /* renamed from: ᴓ */
        public AbstractC0527 mo2225() {
            return this.f20659;
        }

        /* renamed from: ⷊ, reason: contains not printable characters */
        public void m22292() {
            try {
                this.f20659.m2187(AbstractC0527.EnumC0532.DESTROYED);
            } catch (IllegalStateException unused) {
            }
        }

        /* renamed from: 㦗, reason: contains not printable characters */
        public boolean m22293() {
            return this.f20659.mo2184() == AbstractC0527.EnumC0532.DESTROYED;
        }
    }


```
