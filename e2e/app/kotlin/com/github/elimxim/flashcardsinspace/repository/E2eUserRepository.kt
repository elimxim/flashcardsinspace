package com.github.elimxim.flashcardsinspace.repository

import com.github.elimxim.flashcardsinspace.user.User
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.Repository
import org.springframework.transaction.annotation.Transactional

interface E2eUserRepository : Repository<User, Long> {
    @Transactional
    @Modifying
    @Query("UPDATE User u SET u.roles = :roles WHERE u.email = :email")
    fun changeRoles(email: String, roles: String)
}
