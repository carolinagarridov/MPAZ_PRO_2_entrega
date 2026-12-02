package com.example.mpaz_pro_2.data.remote

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import okhttp3.Interceptor
import okhttp3.Response

/** Guarda en memoria el JWT activo (la copia persistente vive en Room, tabla session). */
object TokenStore {
    @Volatile
    var token: String? = null

    private val _unauthorized = MutableSharedFlow<Unit>(extraBufferCapacity = 1)

    /** Emite cuando el servidor responde 401 con un token ya enviado (token expirado o inválido). */
    val unauthorized: SharedFlow<Unit> = _unauthorized

    fun notifyUnauthorized() {
        _unauthorized.tryEmit(Unit)
    }
}

/** Agrega "Authorization: Bearer <token>" a cada petición hacia el API Gateway. */
class AuthInterceptor : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val original = chain.request()
        val token = TokenStore.token
        val request = if (token != null) {
            original.newBuilder().header("Authorization", "Bearer $token").build()
        } else {
            original
        }
        val response = chain.proceed(request)
        if (response.code == 401 && token != null) {
            TokenStore.notifyUnauthorized()
        }
        return response
    }
}