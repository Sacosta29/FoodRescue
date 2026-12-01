package com.example.foodrescue.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [User::class, Business::class, FoodOffer::class, Reservation::class],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun userDao(): UserDao
    abstract fun businessDao(): BusinessDao
    abstract fun offerDao(): OfferDao
    abstract fun reservationDao(): ReservationDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun get(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "food_rescue.db"
                )
                .addCallback(SeedCallback())
                .build()
                INSTANCE = instance
                instance
            }
        }
    }

    private class SeedCallback : Callback() {
        override fun onCreate(db: SupportSQLiteDatabase) {
            super.onCreate(db)
            INSTANCE?.let { database ->
                CoroutineScope(Dispatchers.IO).launch {
                    seedDatabase(database)
                }
            }
        }
    }
}

suspend fun seedDatabase(db: AppDatabase) {
    val businessDao = db.businessDao()
    val offerDao = db.offerDao()

    if (businessDao.count() == 0) {
        val now = System.currentTimeMillis()

        val b1 = Business(
            name = "Sweet Paris Bakery",
            businessType = Categories.BAKERY,
            address = "123 Baker Street, Cityville",
            latitude = 40.7128,
            longitude = -74.0060,
            phone = "+1 555-0192",
            description = "Artisan bakery with fresh daily pastries and breads."
        )
        val b2 = Business(
            name = "Green Leaf Supermarket",
            businessType = Categories.GROCERIES,
            address = "456 Market Ave, Cityville",
            latitude = 40.7150,
            longitude = -74.0100,
            phone = "+1 555-0183",
            description = "Local organic supermarket with fresh produce."
        )
        val b3 = Business(
            name = "Trattoria Bella",
            businessType = Categories.RESTAURANT,
            address = "789 Pasta Lane, Cityville",
            latitude = 40.7100,
            longitude = -74.0020,
            phone = "+1 555-0174",
            description = "Authentic Italian restaurant and pizzeria."
        )

        val bIds = businessDao.insertAll(listOf(b1, b2, b3))

        val o1 = FoodOffer(
            businessId = bIds[0],
            title = "Daily Pastry Mystery Bag",
            description = "A surprise assortment of 4-5 fresh artisanal pastries and croissants from today's bake.",
            category = Categories.BAKERY,
            dietaryTags = "Vegetarian",
            isMysteryBag = true,
            isFeatured = true,
            originalPrice = 15.0,
            discountedPrice = 4.99,
            quantityAvailable = 5,
            pickupStart = now + 1 * 3600 * 1000L,
            pickupEnd = now + 3 * 3600 * 1000L,
            reservationDeadline = now + 2 * 3600 * 1000L
        )
        val o2 = FoodOffer(
            businessId = bIds[1],
            title = "Produce Rescue Box",
            description = "Fresh fruits and vegetables that are slightly imperfect but delicious and nutritious.",
            category = Categories.GROCERIES,
            dietaryTags = "Vegan,Gluten-free",
            isMysteryBag = true,
            isFeatured = true,
            originalPrice = 20.0,
            discountedPrice = 6.50,
            quantityAvailable = 3,
            pickupStart = now + 2 * 3600 * 1000L,
            pickupEnd = now + 5 * 3600 * 1000L,
            reservationDeadline = now + 4 * 3600 * 1000L
        )
        val o3 = FoodOffer(
            businessId = bIds[2],
            title = "Evening Pizza & Panini Bag",
            description = "Assorted gourmet pizza slices and freshly prepared paninis.",
            category = Categories.RESTAURANT,
            dietaryTags = "Vegetarian",
            isMysteryBag = true,
            isFeatured = false,
            originalPrice = 18.0,
            discountedPrice = 5.99,
            quantityAvailable = 4,
            pickupStart = now + 3 * 3600 * 1000L,
            pickupEnd = now + 6 * 3600 * 1000L,
            reservationDeadline = now + 5 * 3600 * 1000L
        )

        offerDao.insertAll(listOf(o1, o2, o3))
    }
}
