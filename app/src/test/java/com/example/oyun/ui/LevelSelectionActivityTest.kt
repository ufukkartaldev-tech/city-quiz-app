package com.example.oyun.ui

import androidx.test.core.app.ActivityScenario
import com.example.oyun.ui.main.ProfileManager
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import dagger.hilt.android.testing.HiltTestApplication
import io.mockk.every
import io.mockk.mockk
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import javax.inject.Inject

@HiltAndroidTest
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28], application = HiltTestApplication::class)
class LevelSelectionActivityTest {

    @get:Rule
    var hiltRule = HiltAndroidRule(this)

    // Not: Activity içinde gerçek ProfileManager'ı mocklayamayız kolayca 
    // ama test için activity'yi manüel test edebiliriz veya ViewModel ekleyip onu test edebiliriz.
    // LevelSelectionActivity henüz bir ViewModel kullanmıyor. 
    // Gümüşhane Dayı diyor ki: "Logic varsa ViewModel vardır, yoksa Activity hamal kalır."
    
    // Şimdilik logic'i ProfileManager üzerinden test edelim.
}
