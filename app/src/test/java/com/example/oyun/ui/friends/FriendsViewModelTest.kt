package com.example.oyun.ui.friends

import androidx.arch.core.executor.testing.InstantTaskExecutorRule
import com.example.oyun.data.remote.Friend
import com.example.oyun.data.remote.FriendRequest
import com.example.oyun.data.remote.FriendsRepository
import com.example.oyun.data.remote.RequestStatus
import io.mockk.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.*
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class FriendsViewModelTest {

    @get:Rule
    val instantExecutorRule = InstantTaskExecutorRule()

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var mockRepository: FriendsRepository
    private lateinit var viewModel: FriendsViewModel

    private val sampleFriend = Friend(
        uid = "friend_1",
        username = "Ahmet",
        score = 150,
        level = 3,
        isOnline = true
    )

    private val sampleRequest = FriendRequest(
        id = "req_1",
        fromUid = "user_2",
        fromUsername = "Ayşe",
        toUid = "current_user",
        status = RequestStatus.PENDING
    )

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        mockRepository = mockk(relaxed = true)

        every { mockRepository.getFriends() } returns flowOf(listOf(sampleFriend))
        every { mockRepository.getIncomingRequests() } returns flowOf(listOf(sampleRequest))

        viewModel = FriendsViewModel(mockRepository)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
        clearAllMocks()
    }

    @Test
    fun `loadData should update uiState with friends and requests`() = runTest {
        testDispatcher.scheduler.advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isLoading)
        assertEquals(1, state.friends.size)
        assertEquals("Ahmet", state.friends[0].username)
        assertEquals(1, state.incomingRequests.size)
        assertEquals("Ayşe", state.incomingRequests[0].fromUsername)
    }

    @Test
    fun `sendFriendRequest should emit success toast when repository succeeds`() = runTest {
        coEvery { mockRepository.sendFriendRequestByQuery("Mehmet") } returns Result.success("Mehmet")

        var receivedToast: String? = null
        val collectJob = launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.events.collect { event ->
                if (event is FriendsUiEvent.ShowToast) {
                    receivedToast = event.message
                }
            }
        }

        viewModel.sendFriendRequest("Mehmet")
        testDispatcher.scheduler.advanceUntilIdle()

        assertNotNull(receivedToast)
        assertTrue(receivedToast!!.contains("Mehmet"))
        assertTrue(receivedToast!!.contains("isteği gönderildi"))

        collectJob.cancel()
    }

    @Test
    fun `sendFriendRequest should emit error toast when repository fails`() = runTest {
        coEvery { mockRepository.sendFriendRequestByQuery("AlreadyFriend") } returns Result.failure(Exception("Already friends"))

        var receivedToast: String? = null
        val collectJob = launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.events.collect { event ->
                if (event is FriendsUiEvent.ShowToast) {
                    receivedToast = event.message
                }
            }
        }

        viewModel.sendFriendRequest("AlreadyFriend")
        testDispatcher.scheduler.advanceUntilIdle()

        assertNotNull(receivedToast)
        assertTrue(receivedToast!!.contains("zaten arkadaşsınız"))

        collectJob.cancel()
    }

    @Test
    fun `acceptFriendRequest should invoke repository and emit toast on success`() = runTest {
        coEvery { mockRepository.acceptFriendRequest("req_1") } returns Result.success(Unit)

        var receivedToast: String? = null
        val collectJob = launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.events.collect { event ->
                if (event is FriendsUiEvent.ShowToast) {
                    receivedToast = event.message
                }
            }
        }

        viewModel.acceptFriendRequest("req_1")
        testDispatcher.scheduler.advanceUntilIdle()

        coVerify { mockRepository.acceptFriendRequest("req_1") }
        assertEquals("Arkadaşlık isteği kabul edildi!", receivedToast)

        collectJob.cancel()
    }

    @Test
    fun `rejectFriendRequest should invoke repository and emit toast on success`() = runTest {
        coEvery { mockRepository.rejectFriendRequest("req_1") } returns Result.success(Unit)

        var receivedToast: String? = null
        val collectJob = launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.events.collect { event ->
                if (event is FriendsUiEvent.ShowToast) {
                    receivedToast = event.message
                }
            }
        }

        viewModel.rejectFriendRequest("req_1")
        testDispatcher.scheduler.advanceUntilIdle()

        coVerify { mockRepository.rejectFriendRequest("req_1") }
        assertEquals("Arkadaşlık isteği reddedildi", receivedToast)

        collectJob.cancel()
    }

    @Test
    fun `removeFriend should invoke repository and emit toast on success`() = runTest {
        coEvery { mockRepository.removeFriend("friend_1") } returns Result.success(Unit)

        var receivedToast: String? = null
        val collectJob = launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.events.collect { event ->
                if (event is FriendsUiEvent.ShowToast) {
                    receivedToast = event.message
                }
            }
        }

        viewModel.removeFriend("friend_1")
        testDispatcher.scheduler.advanceUntilIdle()

        coVerify { mockRepository.removeFriend("friend_1") }
        assertEquals("Arkadaş silindi", receivedToast)

        collectJob.cancel()
    }
}
