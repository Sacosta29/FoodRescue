package com.example.foodrescue.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Category and dietary values are stored as plain Strings (no TypeConverters needed).
 * Multiple tags are stored comma-separated, e.g. "Vegan,Gluten-free".
 * Times are epoch milliseconds (Long).
 */
object Categories {
    const val BAKERY = "Bakery"
    const val DELI = "Deli"
    const val RESTAURANT = "Restaurant"
    const val GROCERIES = "Groceries"
    const val DESSERTS = "Desserts"
    const val DRINKS = "Drinks"
    val all = listOf(BAKERY, DELI, RESTAURANT, GROCERIES, DESSERTS, DRINKS)
}

object DietaryTags {
    val all = listOf("Vegetarian", "Vegan", "Gluten-free", "Dairy-free", "Nut-free", "Halal", "Kosher")
}

object ReservationStatus {
    const val CONFIRMED = "confirmed"
    const val COLLECTED = "collected"
    const val CANCELLED = "cancelled"
    const val EXPIRED = "expired"
}

@Entity(tableName = "users", indices = [Index(value = ["email"], unique = true)])
data class User(
    @PrimaryKey(autoGenerate = true) val userId: Long = 0,
    val fullName: String,
    val email: String,
    val passwordHash: String,
    val address: String? = null,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val dietaryPrefs: String = "",
    val preferredCategories: String = "",
    val prefPickupFrom: String? = null,   // "HH:mm"
    val prefPickupTo: String? = null,     // "HH:mm"
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "businesses")
data class Business(
    @PrimaryKey(autoGenerate = true) val businessId: Long = 0,
    val name: String,
    val businessType: String,
    val address: String,
    val latitude: Double,
    val longitude: Double,
    val phone: String? = null,
    val description: String? = null
)

@Entity(
    tableName = "food_offers",
    foreignKeys = [
        ForeignKey(
            entity = Business::class,
            parentColumns = ["businessId"],
            childColumns = ["businessId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("businessId")]
)
data class FoodOffer(
    @PrimaryKey(autoGenerate = true) val offerId: Long = 0,
    val businessId: Long,
    val title: String,
    val description: String,
    val category: String,
    val dietaryTags: String = "",
    val isMysteryBag: Boolean = true,
    val isFeatured: Boolean = false,
    val originalPrice: Double,
    val discountedPrice: Double,
    val quantityAvailable: Int,
    val pickupStart: Long,
    val pickupEnd: Long,
    val reservationDeadline: Long,
    val cancellationCutoffHours: Int = 2
)

@Entity(
    tableName = "reservations",
    foreignKeys = [
        ForeignKey(
            entity = User::class,
            parentColumns = ["userId"],
            childColumns = ["userId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = FoodOffer::class,
            parentColumns = ["offerId"],
            childColumns = ["offerId"],
            onDelete = ForeignKey.RESTRICT
        )
    ],
    indices = [
        Index("userId"),
        Index("offerId"),
        Index(value = ["confirmationCode"], unique = true)
    ]
)
data class Reservation(
    @PrimaryKey(autoGenerate = true) val reservationId: Long = 0,
    val userId: Long,
    val offerId: Long,
    val confirmationCode: String,
    val pricePaid: Double,
    val originalValue: Double,            // snapshot, used for "money saved"
    val status: String = ReservationStatus.CONFIRMED,
    @ColumnInfo(defaultValue = "0") val reservedAt: Long = System.currentTimeMillis()
)