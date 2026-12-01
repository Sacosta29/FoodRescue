package com.example.foodrescue.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

/** Offer joined with its business, so screens get everything in one object. */
data class OfferWithBusiness(
    val offerId: Long,
    val businessId: Long,
    val title: String,
    val description: String,
    val category: String,
    val dietaryTags: String,
    val isMysteryBag: Boolean,
    val isFeatured: Boolean,
    val originalPrice: Double,
    val discountedPrice: Double,
    val quantityAvailable: Int,
    val pickupStart: Long,
    val pickupEnd: Long,
    val reservationDeadline: Long,
    val cancellationCutoffHours: Int,
    val businessName: String,
    val businessAddress: String,
    val businessLat: Double,
    val businessLng: Double
)

/** Reservation joined with offer + business info for the My Reservations screen. */
data class ReservationDetails(
    val reservationId: Long,
    val confirmationCode: String,
    val status: String,
    val pricePaid: Double,
    val originalValue: Double,
    val reservedAt: Long,
    val offerId: Long,
    val title: String,
    val pickupStart: Long,
    val pickupEnd: Long,
    val cancellationCutoffHours: Int,
    val businessName: String,
    val businessAddress: String
)

@Dao
interface UserDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(user: User): Long

    @Query("SELECT * FROM users WHERE email = :email LIMIT 1")
    suspend fun getByEmail(email: String): User?

    @Query("SELECT * FROM users WHERE userId = :id")
    fun observeById(id: Long): Flow<User?>

    @Query("SELECT * FROM users WHERE userId = :id")
    suspend fun getById(id: Long): User?

    @Update
    suspend fun update(user: User)
}

@Dao
interface BusinessDao {
    @Insert
    suspend fun insertAll(businesses: List<Business>): List<Long>

    @Query("SELECT * FROM businesses")
    fun observeAll(): Flow<List<Business>>

    @Query("SELECT COUNT(*) FROM businesses")
    suspend fun count(): Int
}

@Dao
interface OfferDao {
    @Insert
    suspend fun insertAll(offers: List<FoodOffer>)

    /** Offers still reservable right now. Filter by category / diet / distance in the ViewModel. */
    @Query(
        """
        SELECT o.offerId, o.businessId, o.title, o.description, o.category, o.dietaryTags,
               o.isMysteryBag, o.isFeatured, o.originalPrice, o.discountedPrice,
               o.quantityAvailable, o.pickupStart, o.pickupEnd, o.reservationDeadline,
               o.cancellationCutoffHours,
               b.name AS businessName, b.address AS businessAddress,
               b.latitude AS businessLat, b.longitude AS businessLng
        FROM food_offers o JOIN businesses b ON b.businessId = o.businessId
        WHERE o.quantityAvailable > 0 AND o.reservationDeadline > :now
        ORDER BY o.pickupStart
        """
    )
    fun observeActiveOffers(now: Long): Flow<List<OfferWithBusiness>>

    @Query(
        """
        SELECT o.offerId, o.businessId, o.title, o.description, o.category, o.dietaryTags,
               o.isMysteryBag, o.isFeatured, o.originalPrice, o.discountedPrice,
               o.quantityAvailable, o.pickupStart, o.pickupEnd, o.reservationDeadline,
               o.cancellationCutoffHours,
               b.name AS businessName, b.address AS businessAddress,
               b.latitude AS businessLat, b.longitude AS businessLng
        FROM food_offers o JOIN businesses b ON b.businessId = o.businessId
        WHERE o.offerId = :id
        """
    )
    fun observeOffer(id: Long): Flow<OfferWithBusiness?>

    @Query("SELECT * FROM food_offers WHERE offerId = :id")
    suspend fun getById(id: Long): FoodOffer?

    /** Atomic decrement: returns 1 if a bag was taken, 0 if sold out / past deadline. */
    @Query(
        """
        UPDATE food_offers SET quantityAvailable = quantityAvailable - 1
        WHERE offerId = :id AND quantityAvailable > 0 AND reservationDeadline > :now
        """
    )
    suspend fun takeOne(id: Long, now: Long): Int

    @Query("UPDATE food_offers SET quantityAvailable = quantityAvailable + 1 WHERE offerId = :id")
    suspend fun giveBackOne(id: Long)

    @Query("SELECT COUNT(*) FROM food_offers")
    suspend fun count(): Int
}

@Dao
interface ReservationDao {
    @Insert
    suspend fun insert(reservation: Reservation): Long

    @Query("SELECT * FROM reservations WHERE reservationId = :id")
    suspend fun getById(id: Long): Reservation?

    @Query("SELECT COUNT(*) FROM reservations WHERE userId = :userId AND offerId = :offerId AND status = 'confirmed'")
    suspend fun activeCountForOffer(userId: Long, offerId: Long): Int

    @Query("UPDATE reservations SET status = :status WHERE reservationId = :id")
    suspend fun updateStatus(id: Long, status: String)

    @Query(
        """
        SELECT r.reservationId, r.confirmationCode, r.status, r.pricePaid, r.originalValue, r.reservedAt,
               o.offerId, o.title, o.pickupStart, o.pickupEnd, o.cancellationCutoffHours,
               b.name AS businessName, b.address AS businessAddress
        FROM reservations r
        JOIN food_offers o ON o.offerId = r.offerId
        JOIN businesses b ON b.businessId = o.businessId
        WHERE r.userId = :userId
        ORDER BY r.reservedAt DESC
        """
    )
    fun observeForUser(userId: Long): Flow<List<ReservationDetails>>

    /** Money saved on bags actually collected. Null when there are none. */
    @Query(
        """
        SELECT SUM(originalValue - pricePaid) FROM reservations
        WHERE userId = :userId AND status = 'collected'
        """
    )
    fun observeMoneySaved(userId: Long): Flow<Double?>
}