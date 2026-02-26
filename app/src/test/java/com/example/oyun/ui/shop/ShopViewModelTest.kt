package com.example.oyun.ui.shop

import com.example.oyun.ui.main.ProfileManager
import io.mockk.*
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

class ShopViewModelTest {

    private lateinit var viewModel: ShopViewModel
    private lateinit var mockProfileManager: ProfileManager

    @Before
    fun setup() {
        mockProfileManager = mockk(relaxed = true)
        viewModel = ShopViewModel(mockProfileManager)
    }

    @Test
    fun `buyJoker should update coins and result success on successful purchase`() {
        // Given
        val itemName = "Test Item"
        val price = 100
        every { mockProfileManager.spendCoins(price) } returns true
        every { mockProfileManager.getCoins() } returns 500

        // When
        viewModel.buyJoker(itemName, price, 1, 0, 0)

        // Then
        assertEquals(500, viewModel.coins.value)
        assertTrue(viewModel.purchaseEvent.value is ShopViewModel.PurchaseResult.Success)
        assertEquals(itemName, (viewModel.purchaseEvent.value as ShopViewModel.PurchaseResult.Success).itemName)
        verify { mockProfileManager.addJokerRewards(1, 0, 0) }
    }

    @Test
    fun `buyJoker should update result error on failed purchase`() {
        // Given
        val price = 1000
        every { mockProfileManager.spendCoins(price) } returns false

        // When
        viewModel.buyJoker("Expensive Item", price, 0, 0, 1)

        // Then
        assertTrue(viewModel.purchaseEvent.value is ShopViewModel.PurchaseResult.Error)
        verify(exactly = 0) { mockProfileManager.addJokerRewards(any(), any(), any()) }
    }

    @Test
    fun `buyMysteryBox should deduct 300 coins and trigger random reward`() {
        // Given
        val boxPrice = 300
        every { mockProfileManager.getCoins() } returns 500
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
        viewModel.buyJoker("Item", 0, 1, 1, 1)
        assertNotNull(viewModel.purchaseEvent.value)

        // When
        viewModel.clearEvent()

        // Then
        assertNull(viewModel.purchaseEvent.value)
    }
}
