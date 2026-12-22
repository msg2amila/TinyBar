# ProGuard / R8 rules for TinyBar
-keepattributes *Annotation*
-keep public class com.tinybar.app.service.TinyBarListenerService {
    public *;
}
