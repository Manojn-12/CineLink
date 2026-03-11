# Hilt Build Fix - CineLink Project

## Problem
The project was failing to build with the error:
```
error: cannot find symbol
  symbol: variable DaggerCineLinkApplication_HiltComponents_SingletonC
```

This happened because Hilt's Dagger component wasn't being generated properly.

## Root Cause
1. **Wrong Annotation Processor**: The project was using KSP (`ksp()`) for the Hilt compiler instead of KAPT (`kapt()`). Hilt requires KAPT for stable Dagger component generation.
2. **Gradle Build Cache**: Stale cached artifacts from the old KSP configuration were persisting even after switching to KAPT.
3. **KAPT Incremental Compilation**: Was causing issues with Hilt component generation.

## What Was Fixed

### 1. `app/build.gradle.kts`
- ✅ Added `id("org.jetbrains.kotlin.kapt")` plugin
- ✅ Changed Hilt compiler from `ksp("com.google.dagger:hilt-android-compiler:2.48.1")` to `kapt("com.google.dagger:hilt-android-compiler:2.48.1")`
- ✅ Added KAPT configuration block:
  ```kotlin
  kapt {
      correctErrorTypes = true
      useBuildCache = false
  }
  ```
- ✅ Added annotation processor arguments in `defaultConfig`:
  ```kotlin
  javaCompileOptions {
      annotationProcessorOptions {
          arguments += mapOf(
              "dagger.fastInit" to "enabled",
              "dagger.hilt.android.internal.disableAndroidSuperclassValidation" to "true"
          )
      }
  }
  ```

### 2. `gradle.properties`
- ✅ Added KAPT-specific configuration:
  ```properties
  kapt.use.worker.api=true
  kapt.incremental.apt=false
  kapt.include.compile.classpath=false
  ```

### 3. Created Helper Scripts
- ✅ `clean-rebuild.bat` - One-click script to perform a complete clean and rebuild

## How to Build Now

### Option 1: Using Android Studio
1. **File → Invalidate Caches / Restart** (do this once after the fix)
2. **Build → Rebuild Project**
3. Click the **Run** button

### Option 2: Using Command Line
Run the helper script:
```batch
clean-rebuild.bat
```

Or manually:
```batch
gradlew.bat --stop
gradlew.bat clean
gradlew.bat :app:assembleDebug
```

## If Build Fails Again

If you encounter the same error again:

1. **Stop all Gradle daemons**:
   ```batch
   gradlew.bat --stop
   ```

2. **Delete cached directories**:
   ```batch
   rmdir /s /q .gradle
   rmdir /s /q app\build
   rmdir /s /q build
   ```

3. **Rebuild**:
   ```batch
   gradlew.bat :app:assembleDebug
   ```

Or simply run: `clean-rebuild.bat`

## Why This Happens

### KSP vs KAPT
- **KSP** (Kotlin Symbol Processing) is newer and faster but has limited Hilt support
- **KAPT** (Kotlin Annotation Processing Tool) is the stable, official way to use Hilt/Dagger
- Mixing KSP and KAPT can cause build cache conflicts

### Build Cache Issues
- Gradle caches annotation processor outputs for faster builds
- When switching annotation processors (KSP → KAPT), old cached outputs can interfere
- Disabling KAPT build cache (`useBuildCache = false`) prevents this issue

### IDE vs Command Line
- Android Studio maintains its own Gradle daemon and caches
- Command-line builds may succeed while IDE builds fail if IDE caches aren't cleared
- Always use "Invalidate Caches / Restart" after major Gradle changes

## Verification

The build is successful when you see:
```
BUILD SUCCESSFUL in Xs
42 actionable tasks: 42 executed
```

And the app runs without the Hilt component error.

## Future Considerations

### If You Want to Use KSP (Not Recommended Yet)
Hilt has experimental KSP support, but it requires:
- Different Hilt artifacts
- Additional configuration
- May have stability issues

Recommendation: **Stick with KAPT** until Hilt's KSP support is stable.

### Performance
KAPT is slower than KSP, but for this project size, the difference is negligible (seconds).

## Summary
✅ Hilt now properly generates Dagger components using KAPT  
✅ Build cache issues resolved  
✅ Both command-line and IDE builds work  
✅ Helper scripts provided for future use  

---
**Last Updated**: February 5, 2026  
**Status**: ✅ RESOLVED

