package com.example.foodrescue.data

/**
 * TODO: Temporary singleton helper for demo user session management.
 * In a real application, replace this with secure authentication, token storage,
 * and a proper UserSession manager/repository.
 */
object UserSession {
    /** The currently active demo user ID */
    var currentUserId: Long? = null

    /** The currently active demo User entity */
    var currentUser: User? = null
}
