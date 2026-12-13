package com.example

import android.app.Application
import androidx.room.Room
import com.example.data.local.SmartParkDatabase
import com.example.data.local.UserPreferencesRepository
import com.example.data.remote.SmartParkApiService
import com.example.data.repository.SmartParkRepository
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import java.util.concurrent.TimeUnit
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory

class SmartParkApplication : Application() {

    lateinit var repository: SmartParkRepository
        private set

    override fun onCreate() {
        super.onCreate()

        val db = Room.databaseBuilder(
            applicationContext,
            SmartParkDatabase::class.java,
            "smartpark_gate.db",
        )
            .addMigrations(SmartParkDatabase.MIGRATION_1_2)
            .fallbackToDestructiveMigration()
            .build()

        val prefsRepo = UserPreferencesRepository(applicationContext)

        val okHttp = OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .addInterceptor(
                HttpLoggingInterceptor().apply {
                    level = HttpLoggingInterceptor.Level.BASIC
                }
            )
            .build()

        val moshi = Moshi.Builder()
            .addLast(KotlinJsonAdapterFactory())
            .build()

        val retrofit = Retrofit.Builder()
            .baseUrl("https://script.google.com/")
            .client(okHttp)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()

        val apiService = retrofit.create(SmartParkApiService::class.java)

        repository = SmartParkRepository(
            dao = db.smartParkDao(),
            prefsRepo = prefsRepo,
            apiService = apiService,
            moshi = moshi,
        )
    }
}
