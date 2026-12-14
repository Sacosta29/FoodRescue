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
            address = "123 Baker Street, Cork",
            latitude = 51.8985,
            longitude = -8.4756,
            phone = "+353 21 555 0192",
            description = "Artisan bakery with fresh daily pastries and breads."
        )
        val b2 = Business(
            name = "Green Leaf Supermarket",
            businessType = Categories.GROCERIES,
            address = "456 Market Ave, Cork",
            latitude = 51.8990,
            longitude = -8.4740,
            phone = "+353 21 555 0183",
            description = "Local organic supermarket with fresh produce."
        )
        val b3 = Business(
            name = "Trattoria Bella",
            businessType = Categories.RESTAURANT,
            address = "789 Pasta Lane, Cork",
            latitude = 51.8970,
            longitude = -8.4780,
            phone = "+353 21 555 0174",
            description = "Authentic Italian restaurant and pizzeria."
        )
        val b4 = Business(
            name = "The Market Deli & Café",
            businessType = Categories.DELI,
            address = "12 St Patrick's Street, Cork",
            latitude = 51.8980,
            longitude = -8.4720,
            phone = "+353 21 555 0165",
            description = "Freshly prepared gourmet sandwiches, salads, and soups."
        )
        val b5 = Business(
            name = "Sweet Treats & Pastries",
            businessType = Categories.DESSERTS,
            address = "45 Oliver Plunkett Street, Cork",
            latitude = 51.8965,
            longitude = -8.4710,
            phone = "+353 21 555 0156",
            description = "Handcrafted cakes, cupcakes, and decadent desserts."
        )
        val b6 = Business(
            name = "Cork Artisan Drinks & Juices",
            businessType = Categories.DRINKS,
            address = "88 Grand Parade, Cork",
            latitude = 51.8960,
            longitude = -8.4750,
            phone = "+353 21 555 0147",
            description = "Cold-pressed juices, organic smoothies, and specialty teas."
        )
        val b7 = Business(
            name = "Lee Valley Halal Grill",
            businessType = Categories.RESTAURANT,
            address = "15 Washington Street, Cork",
            latitude = 51.8975,
            longitude = -8.4790,
            phone = "+353 21 555 0138",
            description = "Delicious Middle Eastern grilled skewers, falafel, and sides."
        )
        val b8 = Business(
            name = "Shandon Kosher & Vegan Kitchen",
            businessType = Categories.DELI,
            address = "5 MacCurtain Street, Cork",
            latitude = 51.9010,
            longitude = -8.4680,
            phone = "+353 21 555 0129",
            description = "Wholesome plant-based and kosher certified lunch boxes."
        )

        val bIds = businessDao.insertAll(listOf(b1, b2, b3, b4, b5, b6, b7, b8))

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
        val o4 = FoodOffer(
            businessId = bIds[3],
            title = "Artisan Sandwich Bag",
            description = "Selection of 2 gourmet deli sandwiches made fresh today.",
            category = Categories.DELI,
            dietaryTags = "Halal,Dairy-free",
            isMysteryBag = true,
            isFeatured = true,
            originalPrice = 14.0,
            discountedPrice = 4.50,
            quantityAvailable = 4,
            pickupStart = now + 1 * 3600 * 1000L,
            pickupEnd = now + 4 * 3600 * 1000L,
            reservationDeadline = now + 3 * 3600 * 1000L
        )
        val o5 = FoodOffer(
            businessId = bIds[3],
            title = "Gourmet Salad & Soup Box",
            description = "Hearty seasonal soup and fresh garden salad with house dressing.",
            category = Categories.DELI,
            dietaryTags = "Vegan,Gluten-free,Nut-free",
            isMysteryBag = false,
            isFeatured = false,
            originalPrice = 12.0,
            discountedPrice = 3.99,
            quantityAvailable = 3,
            pickupStart = now + 2 * 3600 * 1000L,
            pickupEnd = now + 5 * 3600 * 1000L,
            reservationDeadline = now + 4 * 3600 * 1000L
        )
        val o6 = FoodOffer(
            businessId = bIds[4],
            title = "Decadent Dessert Surprise",
            description = "A sweet mix of tarts, brownies, and cake slices.",
            category = Categories.DESSERTS,
            dietaryTags = "Vegetarian,Nut-free",
            isMysteryBag = true,
            isFeatured = true,
            originalPrice = 16.0,
            discountedPrice = 5.50,
            quantityAvailable = 5,
            pickupStart = now + 3 * 3600 * 1000L,
            pickupEnd = now + 6 * 3600 * 1000L,
            reservationDeadline = now + 5 * 3600 * 1000L
        )
        val o7 = FoodOffer(
            businessId = bIds[4],
            title = "Vegan & GF Cupcake Box",
            description = "4 deliciously moist allergen-friendly cupcakes.",
            category = Categories.DESSERTS,
            dietaryTags = "Vegan,Gluten-free,Dairy-free",
            isMysteryBag = false,
            isFeatured = false,
            originalPrice = 15.0,
            discountedPrice = 4.99,
            quantityAvailable = 2,
            pickupStart = now + 1 * 3600 * 1000L,
            pickupEnd = now + 4 * 3600 * 1000L,
            reservationDeadline = now + 3 * 3600 * 1000L
        )
        val o8 = FoodOffer(
            businessId = bIds[5],
            title = "Cold-Pressed Juice Selection",
            description = "3 bottles of fresh fruit and veggie cold-pressed juices.",
            category = Categories.DRINKS,
            dietaryTags = "Vegan,Gluten-free,Dairy-free,Nut-free,Kosher",
            isMysteryBag = true,
            isFeatured = false,
            originalPrice = 13.50,
            discountedPrice = 4.25,
            quantityAvailable = 6,
            pickupStart = now + 1 * 3600 * 1000L,
            pickupEnd = now + 5 * 3600 * 1000L,
            reservationDeadline = now + 4 * 3600 * 1000L
        )
        val o9 = FoodOffer(
            businessId = bIds[5],
            title = "Artisan Smoothie & Tea Pack",
            description = "Two large fresh fruit smoothies and an iced specialty tea.",
            category = Categories.DRINKS,
            dietaryTags = "Vegetarian,Halal,Kosher",
            isMysteryBag = false,
            isFeatured = false,
            originalPrice = 12.0,
            discountedPrice = 3.75,
            quantityAvailable = 4,
            pickupStart = now + 2 * 3600 * 1000L,
            pickupEnd = now + 5 * 3600 * 1000L,
            reservationDeadline = now + 4 * 3600 * 1000L
        )
        val o10 = FoodOffer(
            businessId = bIds[6],
            title = "Mediterranean Grill Feast",
            description = "Chicken & lamb shawarma platter with rice, pita, and garlic sauce.",
            category = Categories.RESTAURANT,
            dietaryTags = "Halal,Dairy-free,Nut-free",
            isMysteryBag = false,
            isFeatured = true,
            originalPrice = 19.0,
            discountedPrice = 6.99,
            quantityAvailable = 5,
            pickupStart = now + 4 * 3600 * 1000L,
            pickupEnd = now + 7 * 3600 * 1000L,
            reservationDeadline = now + 6 * 3600 * 1000L
        )
        val o11 = FoodOffer(
            businessId = bIds[6],
            title = "Kosher Style Falafel & Hummus Box",
            description = "Crispy golden falafel balls with smooth hummus and fresh tabbouleh.",
            category = Categories.RESTAURANT,
            dietaryTags = "Kosher,Vegetarian,Vegan,Gluten-free",
            isMysteryBag = true,
            isFeatured = false,
            originalPrice = 14.50,
            discountedPrice = 4.75,
            quantityAvailable = 4,
            pickupStart = now + 2 * 3600 * 1000L,
            pickupEnd = now + 6 * 3600 * 1000L,
            reservationDeadline = now + 5 * 3600 * 1000L
        )
        val o12 = FoodOffer(
            businessId = bIds[7],
            title = "Plant-Based Lunch Bundle",
            description = "Kosher-certified plant-based wrap with roasted veggies and side salad.",
            category = Categories.DELI,
            dietaryTags = "Vegan,Kosher,Nut-free",
            isMysteryBag = false,
            isFeatured = false,
            originalPrice = 13.0,
            discountedPrice = 4.25,
            quantityAvailable = 3,
            pickupStart = now + 1 * 3600 * 1000L,
            pickupEnd = now + 4 * 3600 * 1000L,
            reservationDeadline = now + 3 * 3600 * 1000L
        )
        val o13 = FoodOffer(
            businessId = bIds[0],
            title = "Sourdough & Baguette Box",
            description = "Two fresh sourdough loaves and artisan baguettes from the day's bake.",
            category = Categories.BAKERY,
            dietaryTags = "Vegan,Dairy-free,Nut-free,Halal",
            isMysteryBag = true,
            isFeatured = false,
            originalPrice = 11.0,
            discountedPrice = 3.50,
            quantityAvailable = 4,
            pickupStart = now + 2 * 3600 * 1000L,
            pickupEnd = now + 5 * 3600 * 1000L,
            reservationDeadline = now + 4 * 3600 * 1000L
        )
        val o14 = FoodOffer(
            businessId = bIds[1],
            title = "Organic Fruit & Nut Box",
            description = "Assorted organic berries, apples, and raw almonds.",
            category = Categories.GROCERIES,
            dietaryTags = "Vegetarian,Gluten-free,Kosher",
            isMysteryBag = false,
            isFeatured = false,
            originalPrice = 17.0,
            discountedPrice = 5.25,
            quantityAvailable = 3,
            pickupStart = now + 3 * 3600 * 1000L,
            pickupEnd = now + 6 * 3600 * 1000L,
            reservationDeadline = now + 5 * 3600 * 1000L
        )
        val o15 = FoodOffer(
            businessId = bIds[2],
            title = "Gluten-Free Pasta Delight",
            description = "Gluten-free penne arrabbiata with fresh basil.",
            category = Categories.RESTAURANT,
            dietaryTags = "Gluten-free,Vegetarian,Halal",
            isMysteryBag = false,
            isFeatured = false,
            originalPrice = 16.50,
            discountedPrice = 5.25,
            quantityAvailable = 4,
            pickupStart = now + 2 * 3600 * 1000L,
            pickupEnd = now + 5 * 3600 * 1000L,
            reservationDeadline = now + 4 * 3600 * 1000L
        )

        offerDao.insertAll(listOf(o1, o2, o3, o4, o5, o6, o7, o8, o9, o10, o11, o12, o13, o14, o15))
    }
}
