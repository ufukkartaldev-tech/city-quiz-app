package com.example.oyun.data.remote

import android.content.SharedPreferences
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import io.mockk.*
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

class AuthRepositoryTest {

    private lateinit var repository: AuthRepository
    private lateinit var mockAuth: FirebaseAuth
    private lateinit var mockPrefs: SharedPreferences
    private lateinit var mockEditor: SharedPreferences.Editor

    @Before
    fun setup() {
        mockAuth = mockk(relaxed = true)
        mockPrefs = mockk(relaxed = true)
        mockEditor = mockk(relaxed = true)
        
        every { mockPrefs.edit() } returns mockEditor
        every { mockEditor.putString(any(), any()) } returns mockEditor
        
        repository = AuthRepository(mockAuth, mockPrefs)
    }

    @Test
    fun `isUserLoggedIn should return true when firebase user exists`() {
        // Given
        val mockUser = mockk<FirebaseUser>()
        every { mockAuth.currentUser } returns mockUser

        // When
        val result = repository.isUserLoggedIn()

        // Then
        assertTrue(result)
    }

    @Test
    fun `isUserLoggedIn should return false when firebase user is null`() {
        // Given
        every { mockAuth.currentUser } returns null

        // When
        val result = repository.isUserLoggedIn()

        // Then
        assertFalse(result)
    }

    @Test
    fun `signOut should sign out from firebase and reset prefs`() {
        // When
        repository.signOut()

        // Then
        verify { mockAuth.signOut() }
        verify { mockEditor.putString("last_active_user", "Misafir") }
        verify { mockEditor.apply() }
    }

    @Test
    fun `getUserDisplayName should return firebase display name if available`() {
        // Given
        val mockUser = mockk<FirebaseUser>()
        every { mockUser.displayName } returns "Ufuk Kartal"
        every { mockAuth.currentUser } returns mockUser

        // When
        val result = repository.getUserDisplayName()

        // Then
        assertEquals("Ufuk Kartal", result)
    }

    @Test
    fun `getActiveUser should read from preferences`() {
        // Given
        every { mockPrefs.getString("last_active_user", "Misafir") } returns "ActiveUser"

        // When
        val result = repository.getActiveUser()

        // Then
        assertEquals("ActiveUser", result)
    }
}
