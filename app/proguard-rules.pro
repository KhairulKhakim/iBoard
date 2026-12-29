# Keep IME service, custom views, and app entrypoints
-keep class com.iboard.keyboard.IBoardInputMethodService { *; }
-keep class com.iboard.app.MainActivity { *; }
-keep class com.iboard.ui.** { *; }
-dontwarn java.lang.invoke.StringConcatFactory
