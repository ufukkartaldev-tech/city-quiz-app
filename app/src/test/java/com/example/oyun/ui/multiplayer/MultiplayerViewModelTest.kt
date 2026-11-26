package com.example.oyun.ui.multiplayer

import androidx.arch.core.executor.testing.InstantTaskExecutorRule
import com.example.oyun.data.GameRoom
import com.google.firebase.firestore.CollectionReference
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.EventListener
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.ListenerRegistration
import io.mockk.clearAllMocks
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import io.mockk.verify
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test

@ExperimentalCoroutinesApi
class MultiplayerViewModelTest {

    @get:Rule
    val instantExecutorRule = InstantTaskExecutorRule()

    private lateinit var viewModel: MultiplayerViewModel
    private lateinit var mockFirestore: FirebaseFirestore
    private lateinit var mockGameRoomsCollection: CollectionReference
    private lateinit var mockDocRef: DocumentReference
    private val testDispatcher = StandardTestDispatcher()

    private val testUserId = "test_user_123"
    private val testRoomId = "room_456"

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)

        mockFirestore = mockk(relaxed = true)
        mockGameRoomsCollection = mockk(relaxed = true)
        mockDocRef = mockk(relaxed = true)

        every { mockFirestore.collection("game_rooms") } returns mockGameRoomsCollection
        every { mockGameRoomsCollection.document(testRoomId) } returns mockDocRef

        viewModel = MultiplayerViewModel(mockFirestore)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
        clearAllMocks()
    }

    @Test
    fun `updateScore as host should increment hostScore field`() {
        viewModel.updateScore(testRoomId, isHost = true, scoreToAdd = 10)

        verify {
            mockDocRef.update(match<Map<String, Any>> {
                it["hostScore"] is FieldValue
            })
        }
    }

    @Test
    fun `updateScore as guest should increment guestScore field`() {
        viewModel.updateScore(testRoomId, isHost = false, scoreToAdd = 15)

        verify {
            mockDocRef.update(match<Map<String, Any>> {
                it["guestScore"] is FieldValue
            })
        }
    }

    @Test
    fun `updateScore with non-positive score should not call firestore`() {
        viewModel.updateScore(testRoomId, isHost = true, scoreToAdd = 0)

        verify(exactly = 0) { mockDocRef.update(any<Map<String, Any>>()) }
    }

    @Test
    fun `sendEmoji should format lastEmoji message correctly`() {
        viewModel.sendEmoji(testRoomId, testUserId, "👏")

        verify {
            mockDocRef.update(match<Map<String, Any>> {
                val lastEmoji = it["lastEmoji"] as? String ?: ""
                lastEmoji.startsWith("$testUserId|👏|")
            })
        }
    }

    @Test
    fun `markAsFinished should update hostFinished or guestFinished`() {
        viewModel.markAsFinished(testRoomId, isHost = true)
        verify { mockDocRef.update("hostFinished", true) }

        viewModel.markAsFinished(testRoomId, isHost = false)
        verify { mockDocRef.update("guestFinished", true) }
    }

    @Test
    fun `abandonRoom should delete room document`() {
        viewModel.abandonRoom(testRoomId)

        verify { mockDocRef.delete() }
    }

    @Test
    fun `startListening should update roomState when snapshot exists`() = runTest {
        val listenerSlot = slot<EventListener<DocumentSnapshot>>()
        val mockRegistration = mockk<ListenerRegistration>(relaxed = true)
        every { mockDocRef.addSnapshotListener(capture(listenerSlot)) } returns mockRegistration

        val expectedRoom = GameRoom(roomId = testRoomId, hostId = testUserId, hostScore = 100)
        val mockSnapshot = mockk<DocumentSnapshot>()
        every { mockSnapshot.exists() } returns true
        every { mockSnapshot.toObject(GameRoom::class.java) } returns expectedRoom

        viewModel.startListening(testRoomId)
        listenerSlot.captured.onEvent(mockSnapshot, null)

        assertEquals(expectedRoom, viewModel.roomState.value)
    }

    @Test
    fun `startListening should emit error when snapshot does not exist`() = runTest {
        val listenerSlot = slot<EventListener<DocumentSnapshot>>()
        val mockRegistration = mockk<ListenerRegistration>(relaxed = true)
        every { mockDocRef.addSnapshotListener(capture(listenerSlot)) } returns mockRegistration

        val mockSnapshot = mockk<DocumentSnapshot>()
        every { mockSnapshot.exists() } returns false

        var emittedError: String? = null
        val job = launch {
            emittedError = viewModel.errorEvents.first()
        }
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.startListening(testRoomId)
        listenerSlot.captured.onEvent(mockSnapshot, null)
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals("Rakip oyundan ayrıldı.", emittedError)
        job.cancel()
    }

    @Test
    fun `startListening should emit error when firestore returns error`() = runTest {
        val listenerSlot = slot<EventListener<DocumentSnapshot>>()
        val mockRegistration = mockk<ListenerRegistration>(relaxed = true)
        every { mockDocRef.addSnapshotListener(capture(listenerSlot)) } returns mockRegistration

        val mockException = mockk<FirebaseFirestoreException>()

        var emittedError: String? = null
        val job = launch {
            emittedError = viewModel.errorEvents.first()
        }
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.startListening(testRoomId)
        listenerSlot.captured.onEvent(null, mockException)
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals("Bağlantı kesildi!", emittedError)
        job.cancel()
    }
}
