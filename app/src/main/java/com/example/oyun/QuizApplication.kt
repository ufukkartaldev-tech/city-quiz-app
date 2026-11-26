package com.example.oyun

import android.app.Application
import com.example.oyun.data.HybridQuestionRepository
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Bu sınıf, uygulamanın ana giriş noktasıdır. Hilt'in çalışabilmesi için ZORUNLUDUR.
 * Tepesindeki @HiltAndroidApp etiketi, Hilt'e "Bütün sihrini burada başlat" komutunu verir.
 * Bu etiket olmadan, hiçbir @Inject, @Module veya @HiltViewModel çalışmaz.
 * * Bu sınıfın adını AndroidManifest.xml dosyasında <application> etiketinin içinde
 * android:name=".QuizApplication" olarak belirtmeyi UNUTMA!
 */
@HiltAndroidApp
class QuizApplication : Application() {

    @Inject
    lateinit var hybridQuestionRepository: HybridQuestionRepository

    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        applicationScope.launch {
            hybridQuestionRepository.initialize()
        }
    }
}