# Add project specific ProGuard rules here.
# You can control the set of applied configuration files using the
# proguardFiles setting in build.gradle.
#
# For more details, see
#   http://developer.android.com/guide/developing/tools/proguard.html

# If your project uses WebView with JS, uncomment the following
# and specify the fully qualified class name to the JavaScript interface
# class:
#-keepclassmembers class fqcn.of.javascript.interface.for.webview {
#   public *;
#}

# Uncomment this to preserve the line number information for
# debugging stack traces.
#-keepattributes SourceFile,LineNumberTable

# If you keep the line number information, uncomment this to
# hide the original source file name.
#-renamesourcefileattribute SourceFile

# --- Terrarium ---
# Glance creates widgets, receivers and tap actions by reflection (class name + no-arg
# constructor). Without these, R8 strips the constructors (NoSuchMethodException on tap) and
# can merge HeroWidget/SquareWidget into one class (the 2x2 then draws the 4x2 layout).
-keep class com.tobirama.terrarium.widget.HeroWidget { <init>(); }
-keep class com.tobirama.terrarium.widget.SquareWidget { <init>(); }
-keep class com.tobirama.terrarium.widget.HeroWidgetReceiver { <init>(); }
-keep class com.tobirama.terrarium.widget.SquareWidgetReceiver { <init>(); }
-keep class * implements androidx.glance.appwidget.action.ActionCallback { <init>(); }
# WorkManager instantiates workers by class name with (Context, WorkerParameters).
-keep class com.tobirama.terrarium.widget.RefreshWorker { <init>(android.content.Context, androidx.work.WorkerParameters); }
