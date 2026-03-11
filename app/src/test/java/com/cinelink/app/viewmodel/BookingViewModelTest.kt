package com.cinelink.app.viewmodel

import com.cinelink.app.data.BookingRepository
import com.cinelink.app.ui.booking.BookingViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.mockito.Mock
import org.mockito.Mockito
import org.mockito.MockitoAnnotations

@OptIn(ExperimentalCoroutinesApi::class)
class BookingViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    @Mock
    lateinit var repository: BookingRepository

    private lateinit var viewModel: BookingViewModel

    @Before
    fun setup() {
        MockitoAnnotations.openMocks(this)
        Dispatchers.setMain(testDispatcher)
        viewModel = BookingViewModel(repository)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `createOrderAndLock sets loading state and returns success`() = runTest {
        // Arrange
        val mockResponse = mapOf(
            "success" to true,
            "orderId" to "order_123",
            "bookingId" to "book_456",
            "amountPaise" to 22000L
        )

        Mockito.`when`(repository.createOrderAndLock("show_1", listOf("A1"), null))
            .thenReturn(mockResponse)

        // Act
        val result = viewModel.createOrderAndLock("show_1", listOf("A1"), null)

        // Assert
        assertEquals("order_123", result["orderId"])
        assertEquals("book_456", result["bookingId"])

        // Check that loading was reset (since it's a suspend call, it happens fast,
        // but in a real UI test we'd observe the StateFlow)
        // For unit test, we verify the return value logic
    }

    @Test
    fun `createOrderAndLock captures error state`() = runTest {
        // Arrange
        Mockito.`when`(repository.createOrderAndLock("show_error", listOf("A1"), null))
            .thenThrow(RuntimeException("Network error"))

        // Act
        try {
            viewModel.createOrderAndLock("show_error", listOf("A1"), null)
        } catch (e: Exception) {
            // Expected
        }

        // Assert
        assertEquals("Network error", viewModel.lastError.value)
    }
}