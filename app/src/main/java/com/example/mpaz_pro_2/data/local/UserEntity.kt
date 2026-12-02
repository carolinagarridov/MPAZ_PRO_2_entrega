package com.example.mpaz_pro_2.data.local

/** Modelo de usuario en memoria (ya no es tabla Room; la contraseña NUNCA llega a la app). */
data class UserEntity(
    val username: String,
    val name: String,
    val role: String,
    val profileImageUri: String? = null
)