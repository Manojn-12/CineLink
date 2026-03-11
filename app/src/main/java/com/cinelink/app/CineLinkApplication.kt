package com.cinelink.app

import android.app.Application
import android.util.Log
import coil.ImageLoader
import coil.ImageLoaderFactory
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreSettings
import com.google.firebase.functions.FirebaseFunctions
import dagger.hilt.android.HiltAndroidApp
import okhttp3.OkHttpClient

@HiltAndroidApp
class CineLinkApplication : Application(), ImageLoaderFactory {

    override fun onCreate() {
        super.onCreate()
        try {
            // 1. Initialize the Default Firebase App
            if (FirebaseApp.getApps(this).isEmpty()) {
                FirebaseApp.initializeApp(this)
            }

            val host = "10.0.2.2" // Local computer address

            // 2. Redirect GLOBAL default instances to the Emulator
            // This ensures Auth, Firestore, and Functions share the same user session
            FirebaseAuth.getInstance().useEmulator(host, 9099)
            FirebaseFirestore.getInstance().useEmulator(host, 8086) // Matches your firebase.json
            FirebaseFunctions.getInstance("us-central1").useEmulator(host, 5001)

            // 3. Optional: Disable local persistence for a clean testing state
            FirebaseFirestore.getInstance().firestoreSettings = FirebaseFirestoreSettings.Builder()
                .setPersistenceEnabled(false)
                .build()

            Log.d("CineLinkApp", "All default services redirected to localhost (FS:8086)")
        } catch (t: Throwable) {
            Log.e("CineLinkApp", "Initialization failed: ${t.message}")
        }
    }

    override fun newImageLoader(): ImageLoader {
        return ImageLoader.Builder(this)
            .okHttpClient {
                OkHttpClient.Builder()
                    .addInterceptor { chain ->
                        val request = chain.request().newBuilder()
                            .header("User-Agent", "CineLink/1.0").build()
                        chain.proceed(request)
                    }.build()
            }.build()
    }
}