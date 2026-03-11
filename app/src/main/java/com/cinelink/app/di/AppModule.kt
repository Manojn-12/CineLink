package com.cinelink.app.di

import android.content.Context
import com.cinelink.app.BuildConfig
import com.cinelink.app.data.ReferralRepository // Import your repository
import com.cinelink.app.data.BookingRepository  // Import your repository
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.functions.FirebaseFunctions
import com.google.firebase.ktx.Firebase
import com.google.firebase.functions.ktx.functions
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    // --- Firebase Instances ---

    @Provides
    @Singleton
    fun provideFirebaseAuth(): FirebaseAuth {
        val auth = FirebaseAuth.getInstance()
        if (BuildConfig.DEBUG && BuildConfig.USE_EMULATORS) {
            auth.useEmulator("10.0.2.2", 9099)
        }
        return auth
    }

    @Provides
    @Singleton
    fun provideFirestore(): FirebaseFirestore {
        val db = FirebaseFirestore.getInstance()
        if (BuildConfig.DEBUG && BuildConfig.USE_EMULATORS) {
            db.useEmulator("10.0.2.2", 8086)
        }
        return db
    }

    @Provides
    @Singleton
    fun provideFirebaseFunctions(): FirebaseFunctions {
        val funcs = Firebase.functions
        if (BuildConfig.DEBUG && BuildConfig.USE_EMULATORS) {
            funcs.useEmulator("10.0.2.2", 5001)
        }
        return funcs
    }

    // --- Repository Providers (The "Glue" for Step 4) ---

    @Provides
    @Singleton
    fun provideReferralRepository(
        db: FirebaseFirestore,
        auth: FirebaseAuth
    ): ReferralRepository {
        return ReferralRepository(db, auth)
    }

    @Provides
    @Singleton
    fun provideBookingRepository(
        functions: FirebaseFunctions
    ): BookingRepository {
        return BookingRepository(functions)
    }
}