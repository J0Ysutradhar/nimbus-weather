# Nimbus Weather — R8 rules
# Networking uses org.json (built into Android) and HttpURLConnection,
# so there is no reflection-based serialization to keep.
-keepattributes Signature, InnerClasses, EnclosingMethod
-dontwarn org.jetbrains.annotations.**
