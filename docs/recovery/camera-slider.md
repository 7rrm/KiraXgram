# Zoom slider restoration

Application class `CherryZoomSliderView` reconstructs APK `Lߐ;`, classes6.dex.
No placeholder draw/touch methods were substituted: compact presets, expanded
ruler, spring width/selection, zoom interpolation, touch velocity, long-press,
repeat controls, haptics, external zoom synchronization and glass background
binding are present. Internal obfuscated labels remain for non-public methods.

Exact resource proof from APK fields `Lnqa;`: `τ` = 2131233506 =
`drawable/zoom_minus`; `ข` = 2131233507 = `drawable/zoom_plus`.
Theme keys use the previously recovered Theme integer map. Spring API names
were checked against androidx.dynamicanimation 1.0.0 (the version pinned by app).
Glass creation/radius signatures match existing source. Retained delegated
setting strings link camera fixZoomSlider; haptic DEX calls `L㔷;->လ()Z`,
property slot 27, whose retained constructor metadata is disableVibration /
getDisableVibration()Z in CherrygramChatsConfig.

Repairs: static float-property implementation classes, generic property types,
and anonymous synthetic outer receivers. Actual declared slider fields are
excluded from receiver rewriting. Controller interface names match retained
app consumers and the controller's restored implementation.

The real slider and real recovered controller compile TOGETHER with Android36,
CameraX1.6.2 and dynamicanimation1.0.0, using local-only stubs for Telegram,
Theme, Kotlin config/font/glass collaborators. CubicBezierInterpolator is real
app source. This is NOT full Android/app compilation or visual/device parity.
No device touch/rendering tests have run. Full integration remains blocked by
other missing source implementations. Reproduce transformation using
`tools/recovery/restore_camera_slider.py RAW OUTPUT` with javalang installed.
