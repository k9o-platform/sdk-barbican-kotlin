# Consumer R8 rules for the k9o Barbican SDK.
# JNA finds native functions by the names of interface methods, and reads structure fields and callbacks by
# reflection, so the generated uniffi binding and JNA keep their names. The wrapper is ordinary code and is not kept.
-keep class uniffi.k9o_keep_core_ffi_uniffi.** { *; }
-keep class com.sun.jna.** { *; }
# JNA has desktop-only window helpers that refer to AWT, which Android does not have.
-dontwarn java.awt.**
