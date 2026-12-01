package com.example.foodrescue.data

import androidx.room.withTransaction
import kotlinx.coroutines.flow.Flow
import java.security.MessageDigest
import java.security.SecureRandom

sealed class AuthResult {
    data class Success(val user: User) : AuthResult()
    data class Error(val message: String) : AuthResult()
}

sealed class ReserveResult {
    data class Success(val reservationId: Long, val confirmationCode: String) : ReserveResult()
    data class Error(val message: String) : ReserveResult()
}

sealed class CancelResult {
    object Success : CancelResult()
    data class Error(val message: String) : CancelResult()
}

class FoodRepository(private val db: AppDatabase) {

    private val users = db.userDao()
    private val offers = db.offerDao()
    private val reservations = db.reservationDao()
    private val businesses = db.businessDao()

    // ---------- Auth ----------

    suspend fun register(name: String, email: String, password: String): AuthResult {
        val cleanEmail = email.trim().lowercase()
        if (name.isBlank()) return AuthResult.Error("Please enter your name")
        if (!android.util.Patterns.EMAIL_ADDRESS.matcher(cleanEmail).matches())
            return AuthResult.Error("Enter a valid email")
        if (password.length < 6) return AuthResult.Error("Password must be at least 6 characters")
        if (users.getByEmail(cleanEmail) != null) return AuthResult.Error("Email already registered")

        val id = users.insert(
            User(fullName = name.trim(), email = cleanEmail, passwordHash = hashPassword(password))
        )
        return AuthResult.Success(users.getById(id)!!)
    }

    suspend fun login(email: String, password: String): AuthResult {
        val user = users.getByEmail(email.trim().lowercase())
            ?: return AuthResult.Error("No account with that email")
        return if (verifyPassword(password, user.passwordHash)) AuthResult.Success(user)
        else AuthResult.Error("Incorrect password")
    }

    // ---------- Browsing ----------

    fun activeOffers(): Flow<List<OfferWithBusiness>> = offers.observeActiveOffers(System.currentTimeMillis())
    fun offer(id: Long): Flow<OfferWithBusiness?> = offers.observeOffer(id)
    fun businessList() = businesses.observeAll()

    // ---------- Profile ----------

    fun user(id: Long): Flow<User?> = users.observeById(id)
    suspend fun updateUser(user: User) = users.update(user)
    fun myReservations(userId: Long): Flow<List<ReservationDetails>> = reservations.observeForUser(userId)
    fun moneySaved(userId: Long): Flow<Double?> = reservations.observeMoneySaved(userId)

    // ---------- Reserve / cancel ----------

    /** Takes a bag and creates the reservation in ONE transaction, so you can't oversell. */
    suspend fun reserve(userId: Long, offerId: Long): ReserveResult = db.withTransaction {
        val offer = offers.getById(offerId) ?: return@withTransaction ReserveResult.Error("Offer not found")
        if (reservations.activeCountForOffer(userId, offerId) > 0)
            return@withTransaction ReserveResult.Error("You already reserved this offer")

        val taken = offers.takeOne(offerId, System.currentTimeMillis())
        if (taken == 0) return@withTransaction ReserveResult.Error("Sold out or reservation deadline passed")

        val code = generateCode()
        val id = reservations.insert(
            Reservation(
                userId = userId,
                offerId = offerId,
                confirmationCode = code,
                pricePaid = offer.discountedPrice,
                originalValue = offer.originalPrice
            )
        )
        ReserveResult.Success(id, code)
    }

    /** Cancel only if more than cancellationCutoffHours remain before pickup ENDS (per your proposal). */
    suspend fun cancel(reservationId: Long): CancelResult = db.withTransaction {
        val res = reservations.getById(reservationId) ?: return@withTransaction CancelResult.Error("Not found")
        if (res.status != ReservationStatus.CONFIRMED)
            return@withTransaction CancelResult.Error("This reservation can't be cancelled")
        val offer = offers.getById(res.offerId) ?: return@withTransaction CancelResult.Error("Offer not found")

        val cutoff = offer.pickupEnd - offer.cancellationCutoffHours * 60L * 60 * 1000
        if (System.currentTimeMillis() > cutoff)
            return@withTransaction CancelResult.Error(
                "Too late to cancel (must cancel ${offer.cancellationCutoffHours}h before pickup deadline)"
            )

        reservations.updateStatus(reservationId, ReservationStatus.CANCELLED)
        offers.giveBackOne(res.offerId)
        CancelResult.Success
    }

    /** For demo: mark a reservation collected so "money saved" has data to show. */
    suspend fun markCollected(reservationId: Long) =
        reservations.updateStatus(reservationId, ReservationStatus.COLLECTED)

    // ---------- Helpers ----------

    private fun generateCode(): String {
        val chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789" // no look-alike chars (0/O, 1/I)
        val rnd = SecureRandom()
        return (1..8).map { chars[rnd.nextInt(chars.length)] }.joinToString("")
    }

    // Salted SHA-256: fine for a coursework project. Use a proper KDF (bcrypt/Argon2) in production.
    private fun hashPassword(password: String): String {
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        return salt.toHex() + ":" + sha256(salt + password.toByteArray()).toHex()
    }

    private fun verifyPassword(password: String, stored: String): Boolean {
        val (saltHex, hashHex) = stored.split(":").takeIf { it.size == 2 } ?: return false
        return sha256(saltHex.hexToBytes() + password.toByteArray()).toHex() == hashHex
    }

    private fun sha256(data: ByteArray) = MessageDigest.getInstance("SHA-256").digest(data)
    private fun ByteArray.toHex() = joinToString("") { "%02x".format(it) }
    private fun String.hexToBytes() = chunked(2).map { it.toInt(16).toByte() }.toByteArray()
}