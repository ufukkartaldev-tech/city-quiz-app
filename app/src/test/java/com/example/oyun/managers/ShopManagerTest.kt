package com.example.oyun.managers

import com.example.oyun.ui.main.JokerType
import com.example.oyun.ui.main.ProfileManager
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

class ShopManagerTest {

    private lateinit var shopManager: ShopManager
    private lateinit var mockProfileManager: ProfileManager

    @Before
    fun setup() {
        mockProfileManager = mockk(relaxed = true)
        shopManager = ShopManager(mockProfileManager)
    }

    @Test
    fun `buyJoker should fail if user has NOT enough coins`() {
        // Given
        val type = JokerType.FIFTY_FIFTY
        val price = ShopManager.getPrice(type)
        every { mockProfileManager.getCoins() } returns price - 1

        // When
        val result = shopManager.buyJoker(type)

        // Then
        assertFalse(result)
        verify(exactly = 0) { mockProfileManager.spendCoins(any()) }
        verify(exactly = 0) { mockProfileManager.addJoker(any(), any()) }
    }

    @Test
    fun `buyJoker should succeed and update profile if enough coins`() {
        // Given
        val type = JokerType.SKIP
        val price = ShopManager.getPrice(type)
        every { mockProfileManager.getCoins() } returns price + 100
        every { mockProfileManager.spendCoins(price) } returns true

        // When
        val result = shopManager.buyJoker(type)

        // Then
        assertTrue(result)
        verify { mockProfileManager.spendCoins(price) }
        verify { mockProfileManager.addJoker(type, 1) }
    }

    @Test
    fun `buyCityPack should fail if user has NOT enough coins`() {
        // Given
        val packId = "tokat_city_pack"
        val price = ShopManager.PACK_PRICE
        every { mockProfileManager.getCoins() } returns price - 10

        // When
        val result = shopManager.buyCityPack(packId)

        // Then
        assertFalse(result)
        verify(exactly = 0) { mockProfileManager.unlockPack(any()) }
    }

    @Test
    fun `buyCityPack should unlock pack and spend coins successfully`() {
        // Given
        val packId = "gumushane_city_pack"
        val price = ShopManager.PACK_PRICE
        every { mockProfileManager.getCoins() } returns price + 500
        every { mockProfileManager.spendCoins(price) } returns true

        // When
        val result = shopManager.buyCityPack(packId)

        // Then
        assertTrue(result)
        verify { mockProfileManager.unlockPack(packId) }
    }

    @Test
    fun `buyRemoveAds should fail if user has NOT enough coins`() {
        val price = 2500
        every { mockProfileManager.isAdsRemoved() } returns false
        every { mockProfileManager.getCoins() } returns price - 50

        val result = shopManager.buyRemoveAds()

        assertFalse(result)
        verify(exactly = 0) { mockProfileManager.removeAds() }
    }

    @Test
    fun `buyRemoveAds should succeed if user has coins and not already removed`() {
        val price = 2500
        every { mockProfileManager.isAdsRemoved() } returns false
        every { mockProfileManager.getCoins() } returns price + 100
        every { mockProfileManager.spendCoins(price) } returns true

        val result = shopManager.buyRemoveAds()

        assertTrue(result)
        verify { mockProfileManager.removeAds() }
    }

    @Test
    fun `buyRemoveAds should return true immediately if ads already removed`() {
        every { mockProfileManager.isAdsRemoved() } returns true

        val result = shopManager.buyRemoveAds()

        assertTrue(result)
        verify(exactly = 0) { mockProfileManager.spendCoins(any()) }
    }
}
