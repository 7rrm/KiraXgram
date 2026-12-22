# The main app's API 37 bootclasspath no longer describes this legacy API.
# It is supplied by Android on the older devices using the legacy adapter,
# not by the APK. Keep its callback methods and do not optimize through an
# unknown framework superclass. Do not suppress any unrelated missing APIs.
-keep class org.telegram.messenger.support.fingerprint.FingerprintManagerCompatApi23** { *; }
-dontwarn android.hardware.fingerprint.FingerprintManager
-dontwarn android.hardware.fingerprint.FingerprintManager$**
