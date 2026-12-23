# Add project specific ProGuard / R8 rules here.
# AGP 9 runs R8 in full mode, and AndroidX, Room, Coroutines, and
# kotlinx.serialization bundle their own consumer keep rules.

# Navigation 3's NavKeySerializer resolves NavKey subclasses via Class.forName().
-keepnames class * implements androidx.navigation3.runtime.NavKey
