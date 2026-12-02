package com.example.mpaz_pro_2.data.remote

import com.example.mpaz_pro_2.data.model.*
import retrofit2.Response
import retrofit2.http.*

/** Todas las rutas pasan por el API Gateway (puerto 8080). */
interface BackendApiService {

    // ---- auth-service (login y registro son públicos; el resto exige token) ----
    @POST("api/auth/login")
    suspend fun login(@Body body: LoginRequestDto): AuthResponseDto

    @POST("api/auth/register")
    suspend fun register(@Body body: RegisterRequestDto): AuthResponseDto

    @GET("api/usuarios/estudiantes")
    suspend fun getStudents(): List<UserDto>

    // ---- curriculum-service ----
    @GET("api/objetivos")
    suspend fun getObjetivos(): List<ObjetivoDto>

    @POST("api/objetivos")
    suspend fun createObjetivo(@Body objetivo: ObjetivoRequestDto): ObjetivoDto

    @PUT("api/objetivos/{id}")
    suspend fun updateObjetivo(@Path("id") id: Long, @Body objetivo: ObjetivoRequestDto): ObjetivoDto

    @DELETE("api/objetivos/{id}")
    suspend fun deleteObjetivo(@Path("id") id: Long): Response<Unit>

    @GET("api/preguntas")
    suspend fun getPreguntas(@Query("oaCode") oaCode: String): List<PreguntaDto>

    @POST("api/preguntas")
    suspend fun createPregunta(@Body pregunta: PreguntaRequestDto): PreguntaDto

    // ---- evaluation-service ----
    @GET("api/configs/{oaCode}")
    suspend fun getConfig(@Path("oaCode") oaCode: String): Response<ConfigDto>

    @PUT("api/configs/{oaCode}")
    suspend fun saveConfig(@Path("oaCode") oaCode: String, @Body config: ConfigRequestDto): ConfigDto

    @POST("api/intentos")
    suspend fun createIntento(@Body intento: IntentoRequestDto): IntentoDto

    @GET("api/intentos/mis-intentos")
    suspend fun getMyIntentos(): List<IntentoDto>

    @GET("api/intentos")
    suspend fun getAllIntentos(): List<IntentoDto>

    // ---- report-service ----
    @POST("api/informes")
    suspend fun createInforme(@Body informe: InformeRequestDto): InformeDto

    @GET("api/informes")
    suspend fun getAllInformes(): List<InformeDto>

    @GET("api/informes/mis-informes")
    suspend fun getMyInformes(): List<InformeDto>
}