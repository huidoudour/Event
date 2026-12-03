# lib-sqlite 的原生层在 JNI_OnLoad 中按类名注册 org.sqlite.database.* 的方法，
# 这些类一旦被 R8 重命名或裁剪，运行时会出现 UnsatisfiedLinkError。
-keep class org.sqlite.database.** { *; }

# 所有 native 方法名必须保留，JNI 依赖 Java 方法名查找
-keepclasseswithmembernames class * {
    native <methods>;
}
