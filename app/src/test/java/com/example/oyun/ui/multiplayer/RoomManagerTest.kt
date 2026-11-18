package com.example.oyun.ui.multiplayer

import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.FirebaseFirestore
import io.mockk.*
import org.junit.Before
import org.junit.Test

class RoomManagerTest {

    private lateinit var mockDb: FirebaseFirestore
    private lateinit var mockDocRef: DocumentReference
    private val roomId = "test_room"
    private val userId = "user123"

    @Before
    fun setup() {
        mockDb = mockk(relaxed = true)
        mockDocRef = mockk(relaxed = true)
        every { mockDb.collection("game_rooms").document(roomId) } returns mockDocRef
    }

    @Test
    fun `updateScore as host should update hostScore field`() {
        // Given
        val manager = RoomManager(mockDb, roomId, userId, isHost = true, {}, {})

        // When
        manager.updateScore(10)

        // Then
        verify { mockDocRef.update(match<Map<String, Any>> { it.containsKey("hostScore") }) }
    }

    @Test
    fun `updateScore as guest should update guestScore field`() {
        // Given
        val manager = RoomManager(mockDb, roomId, userId, isHost = false, {}, {})

        // When
        manager.updateScore(10)

        // Then
        verify { mockDocRef.update(match<Map<String, Any>> { it.containsKey("guestScore") }) }
    }

    @Test
    fun `sendEmoji should format message correctly`() {
        // Given
        val manager = RoomManager(mockDb, roomId, userId, isHost = true, {}, {})

        // When
        manager.sendEmoji("😊")

        // Then
        verify { 
            mockDocRef.update(match<Map<String, Any>> { 
                val lastEmoji = it["lastEmoji"] as String
                lastEmoji.startsWith("$userId|😊|")
            }) 
        }
    }
}
