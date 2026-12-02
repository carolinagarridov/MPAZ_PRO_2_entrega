package com.example.mpaz_pro_2.data.remote

/** Error legible del backend. fields trae los errores por campo cuando el servidor valida (HTTP 400). */
class BackendException(
    message: String,
    val code: Int = 0,
    val fields: Map<String, String> = emptyMap()
) : Exception(message)