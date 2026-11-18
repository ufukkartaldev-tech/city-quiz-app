package com.example.oyun.ui.shop

import com.example.oyun.managers.ShopManager
import com.example.oyun.ui.main.JokerType
import com.example.oyun.ui.main.ProfileManager
import io.mockk.*
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

class ShopViewModelTest {

    private lateinit var viewModel: ShopViewModel
    private lateinit var mockShopManager: ShopManager
    private lateinit var mockProfileManager: ProfileManager

    @Before
    fun setup() {
        mockShopManager = mockk(relaxed = true)
        mockProfileManager = mockk(relaxed = true)
        every { mockProfileManager.getCoins() } returns 500
        viewModel = ShopViewModel(mockShopManager, mockProfileManager)
    }

    @Test
    fun `buyJoker should update coins and result success on successful purchase`() {
        // Given
        every { mockShopManager.buyJoker(JokerType.FIFTY_FIFTY) } returns true
        every { mockProfileManager.getCoins() } returns 500

        // When
        viewModel.buyJoker(JokerType.FIFTY_FIFTY)

        // Then
        assertEquals(500, viewModel.coins.value)
        assertTrue(viewModel.purchaseEvent.value is ShopViewModel.PurchaseResult.Success)
        assertEquals("50/50 Jokeri", (viewModel.purchaseEvent.value as ShopViewModel.PurchaseResult.Success).itemName)
        verify { mockShopManager.buyJoker(JokerType.FIFTY_FIFTY) }
    }

    @Test
    fun `buyJoker should update result error on failed purchase`() {
        // Given
        every { mockShopManager.buyJoker(JokerType.GAIN_LIFE) } returns false

        // When
        viewModel.buyJoker(JokerType.GAIN_LIFE)

        // Then
        assertTrue(viewModel.purchaseEvent.value is ShopViewModel.PurchaseResult.Error)
    }

    @Test
    fun `buyMysteryBox should deduct 300 coins and trigger random reward`() {
        // Given
        val boxPrice = 300
        every { mockProfileManager.spendCoins(boxPrice) } returns true

        // When
        viewModel.buyMysteryBox()

        // Then
        verify { mockProfileManager.spendCoins(boxPrice) }
        assertTrue(viewModel.purchaseEvent.value is ShopViewModel.PurchaseResult.Success)
    }

    @Test
    fun `clearEvent should reset purchaseEvent to null`() {
        // Given
        every { mockShopManager.buyJoker(JokerType.FIFTY_FIFTY) } returns true
        viewModel.buyJoker(JokerType.FIFTY_FIFTY)
        assertNotNull(viewModel.purchaseEvent.value)

        // When
        viewModel.clearEvent()

        // Then
        assertNull(viewModel.purchaseEvent.value)
    }
}
