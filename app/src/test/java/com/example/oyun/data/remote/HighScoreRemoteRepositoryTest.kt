package com.example.oyun.data.remote

import com.example.oyun.data.HighScore
import com.example.oyun.data.remote.HighScoreRemoteRepository
import com.google.android.gms.tasks.Task
import com.google.firebase.firestore.CollectionReference
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.FirebaseFirestore
import io.mockk.*
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runTest
import org.junit.Before
import org.junit.Test
import org.junit.Assert.*

@OptIn(ExperimentalCoroutinesApi::class)
class HighScoreRemoteRepositoryTest {

    private lateinit var repository: HighScoreRemoteRepository
    private lateinit var mockFirestore: FirebaseFirestore

    @Before
    fun setup() {
        mockFirestore = mockk()
        repository = HighScoreRemoteRepository(mockFirestore)
        
        // .await() bir extension fonksiyondur, mockkStatic gerekir!
        mockkStatic("kotlinx.coroutines.tasks.TasksKt")
    }

    @Test
    fun `uploadHighScore should successfully complete using TasksKt await`() = runTest {
        // Given
        val score = HighScore(userName = "Hero", score = 500)
        val mockCollection = mockk<CollectionReference>()
        val mockDocRef = mockk<DocumentReference>()
        every { mockFirestore.collection(any()) } returns mockCollection
        every { mockCollection.document(any()) } returns mockDocRef
        every { mockDocRef.set(any()) } returns com.google.android.gms.tasks.Tasks.forResult(null)

        // When
        val result = repository.uploadHighScore(score)

        // Then
        assertTrue(result.isSuccess)
        verify { mockDocRef.set(any()) }
    }

    @Test
    fun `uploadHighScore should return failure when task fails`() = runTest {
        // Given
        val score = HighScore(userName = "Unlucky", score = 10)
        val mockCollection = mockk<CollectionReference>()
        val mockDocRef = mockk<DocumentReference>()

        every { mockFirestore.collection(any()) } returns mockCollection
        every { mockCollection.document(any()) } returns mockDocRef
        every { mockDocRef.set(any()) } returns com.google.android.gms.tasks.Tasks.forException(Exception("Firestore Down"))

        // When
        val result = repository.uploadHighScore(score)

        // Then
        assertTrue(result.isFailure)
        assertEquals("Firestore Down", result.exceptionOrNull()?.message)
    }
}
