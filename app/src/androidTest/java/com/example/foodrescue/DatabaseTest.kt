package com.example.foodrescue

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.foodrescue.data.*
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.IOException

@RunWith(AndroidJUnit4::class)
class DatabaseTest {
    private lateinit var db: AppDatabase
    private lateinit var userDao: UserDao
    private lateinit var businessDao: BusinessDao
    private lateinit var offerDao: OfferDao
    private lateinit var reservationDao: ReservationDao

    @Before
    fun createDb() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).allowMainThreadQueries().build()
        userDao = db.userDao()
        businessDao = db.businessDao()
        offerDao = db.offerDao()
        reservationDao = db.reservationDao()
    }

    @After
    @Throws(IOException::class)
    fun closeDb() {
        db.close()
    }

    @Test
    fun testUserInsertAndRetrieve() = runBlocking {
        val user = User(fullName = "Alice Smith", email = "alice@example.com", passwordHash = "hash")
        val id = userDao.insert(user)
        val retrieved = userDao.getById(id)
        assertNotNull(retrieved)
        assertEquals("Alice Smith", retrieved?.fullName)
        assertEquals("alice@example.com", retrieved?.email)
    }

    @Test
    fun testBusinessAndOfferAssociation() = runBlocking {
        val business = Business(name = "Cafe Roma", businessType = Categories.RESTAURANT, address = "10 Main St", latitude = 0.0, longitude = 0.0)
        val bIds = businessDao.insertAll(listOf(business))
        val bId = bIds[0]

        val offer = FoodOffer(
            businessId = bId,
            title = "Panini Box",
            description = "Fresh paninis",
            category = Categories.RESTAURANT,
            originalPrice = 10.0,
            discountedPrice = 3.50,
            quantityAvailable = 2,
            pickupStart = System.currentTimeMillis() + 1000,
            pickupEnd = System.currentTimeMillis() + 5000,
            reservationDeadline = System.currentTimeMillis() + 2000
        )
        offerDao.insertAll(listOf(offer))

        val active = offerDao.observeActiveOffers(System.currentTimeMillis()).first()
        assertEquals(1, active.size)
        assertEquals("Cafe Roma", active[0].businessName)
        assertEquals("Panini Box", active[0].title)
    }

    @Test
    fun testReservationWorkflow() = runBlocking {
        val userId = userDao.insert(User(fullName = "Bob", email = "bob@example.com", passwordHash = "hash"))
        val bIds = businessDao.insertAll(listOf(Business(name = "Bakery", businessType = Categories.BAKERY, address = "20 St", latitude = 0.0, longitude = 0.0)))
        val offerId = 1L
        offerDao.insertAll(listOf(
            FoodOffer(
                offerId = offerId,
                businessId = bIds[0],
                title = "Bag",
                description = "Desc",
                category = Categories.BAKERY,
                originalPrice = 12.0,
                discountedPrice = 4.0,
                quantityAvailable = 5,
                pickupStart = System.currentTimeMillis() + 10000,
                pickupEnd = System.currentTimeMillis() + 50000,
                reservationDeadline = System.currentTimeMillis() + 20000
            )
        ))

        val reservationId = reservationDao.insert(
            Reservation(
                userId = userId,
                offerId = offerId,
                confirmationCode = "ABC12345",
                pricePaid = 4.0,
                originalValue = 12.0
            )
        )
        assertTrue(reservationId > 0)

        val reservations = reservationDao.observeForUser(userId).first()
        assertEquals(1, reservations.size)
        assertEquals("ABC12345", reservations[0].confirmationCode)
        assertEquals(ReservationStatus.CONFIRMED, reservations[0].status)
    }
}
