# Keep JavaScriptInterface methods for WebView <-> Android AdMob bridge
-keepclassmembers class com.mzaini30.gamesantai.MainActivity$WebAppInterface {
    @android.webkit.JavascriptInterface <methods>;
}
-keepattributes JavascriptInterface
-keepattributes *Annotation*

# Google Mobile Ads
-keep class com.google.android.gms.ads.** { *; }
