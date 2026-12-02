package com.example.mpaz_pro_2.data.local

import com.example.mpaz_pro_2.data.model.*
import com.example.mpaz_pro_2.data.remote.ApiService
import com.example.mpaz_pro_2.data.remote.BackendApiService
import com.example.mpaz_pro_2.data.remote.BackendException
import com.example.mpaz_pro_2.data.remote.BackendRetrofitInstance
import com.example.mpaz_pro_2.data.remote.RetrofitInstance
import com.example.mpaz_pro_2.data.remote.TokenStore
import com.example.mpaz_pro_2.data.toEntity
import com.example.mpaz_pro_2.data.toRequest
import com.google.gson.Gson
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.update
import retrofit2.HttpException
import java.io.IOException

/**
 * Fuente única de datos:
 *  - Room (SQLite): solo sesión y datos livianos del dispositivo.
 *  - API Gateway (Retrofit + JWT): usuarios, OA, preguntas, intentos e informes.
 *  - API externa (Retrofit): circulares (jsonplaceholder).
 * Expone las mismas propiedades/funciones que antes para no romper ViewModels ni pantallas.
 */
class AppRepository(
    private val sessionDao: SessionDao,
    private val profileDao: LocalProfileDao,
    private val apiService: ApiService = RetrofitInstance.api,
    private val backendApi: BackendApiService = BackendRetrofitInstance.api
) {
    private val gson = Gson()

    // Cachés en memoria de lo que viene del servidor
    private val _oas = MutableStateFlow<List<CurricularOAEntity>>(emptyList())
    private val _students = MutableStateFlow<List<UserEntity>>(emptyList())
    private val _attempts = MutableStateFlow<List<StudentAttemptEntity>>(emptyList())
    private val _reports = MutableStateFlow<List<PedagogicalReportEntity>>(emptyList())
    private val _questions = MutableStateFlow<Map<String, List<QuestionEntity>>>(emptyMap())
    private val _configs = MutableStateFlow<Map<String, EvaluationConfigEntity>>(emptyMap())

    @Volatile private var currentRole: String? = null
    @Volatile private var currentUsername: String? = null
    private val isStaff: Boolean get() = currentRole == "DOCENTE" || currentRole == "UTP"

    // ---------------- Flujos expuestos (cada colector dispara una recarga) ----------------
    val session: Flow<SessionEntity?> = sessionDao.observe()

    val allOAs: Flow<List<CurricularOAEntity>> = _oas.onStart { refreshOAs() }

    val authorizedOAs: Flow<List<CurricularOAEntity>> = _oas
        .map { list -> list.filter { it.status == "AUTORIZADO" || it.status == "PUBLICADO" } }
        .onStart { refreshOAs() }

    val publishedOAs: Flow<List<CurricularOAEntity>> = _oas
        .map { list -> list.filter { it.status == "PUBLICADO" } }
        .onStart { refreshOAs() }

    val allStudents: Flow<List<UserEntity>> = combine(
        _students.onStart { refreshStudents() },
        profileDao.observeAll()
    ) { students, profiles ->
        val images = profiles.associate { it.username to it.imageUri }
        students.map { it.copy(profileImageUri = images[it.username]) }
    }

    val allAttempts: Flow<List<StudentAttemptEntity>> = _attempts.onStart { refreshAttempts() }
    val allReports: Flow<List<PedagogicalReportEntity>> = _reports.onStart { refreshReports() }

    // ---------------- Sesión ----------------
    /** Al abrir la app: si hay sesión guardada y el token no expiró, la reactiva. */
    suspend fun restoreSession(): SessionEntity? {
        val s = sessionDao.get() ?: return null
        if (s.expiresAtMillis <= System.currentTimeMillis()) {
            sessionDao.clear()
            return null
        }
        TokenStore.token = s.token
        currentRole = s.role
        currentUsername = s.username
        return s
    }

    suspend fun login(username: String, password: String): UserEntity {
        val res = call { backendApi.login(LoginRequestDto(username.trim(), password)) }
        return startSession(res)
    }

    suspend fun register(username: String, name: String, password: String, role: String, imageUri: String?): UserEntity {
        val res = call { backendApi.register(RegisterRequestDto(username.trim(), name.trim(), password, role)) }
        if (imageUri != null) profileDao.save(LocalProfileEntity(res.user.username, imageUri))
        return startSession(res)
    }

    suspend fun logout() {
        TokenStore.token = null
        currentRole = null
        currentUsername = null
        sessionDao.clear()
        clearCaches()
    }

    private suspend fun startSession(res: AuthResponseDto): UserEntity {
        TokenStore.token = res.token
        currentRole = res.user.role
        currentUsername = res.user.username
        sessionDao.save(
            SessionEntity(
                token = res.token,
                username = res.user.username,
                name = res.user.name,
                role = res.user.role,
                expiresAtMillis = System.currentTimeMillis() + res.expiresInMinutes * 60_000L
            )
        )
        clearCaches()
        return res.user.toEntity(profileDao.get(res.user.username)?.imageUri)
    }

    private fun clearCaches() {
        _oas.value = emptyList()
        _students.value = emptyList()
        _attempts.value = emptyList()
        _reports.value = emptyList()
        _questions.value = emptyMap()
        _configs.value = emptyMap()
    }

    /** Perfil del usuario con sesión activa, o un estudiante ya cargado. No requiere red. */
    suspend fun getUserByUsername(username: String): UserEntity? {
        val s = sessionDao.get()
        if (s != null && s.username == username) {
            return UserEntity(s.username, s.name, s.role, profileDao.get(username)?.imageUri)
        }
        return _students.value.firstOrNull { it.username == username }
    }

    // ---------------- Recargas ----------------
    suspend fun refreshOAs() {
        safeCall { backendApi.getObjetivos() }?.let { list -> _oas.value = list.map { it.toEntity() } }
    }

    suspend fun refreshStudents() {
        if (!isStaff) return
        safeCall { backendApi.getStudents() }?.let { list -> _students.value = list.map { it.toEntity() } }
    }

    suspend fun refreshAttempts() {
        val list = safeCall { if (isStaff) backendApi.getAllIntentos() else backendApi.getMyIntentos() }
        if (list != null) _attempts.value = list.map { it.toEntity() }
    }

    suspend fun refreshReports() {
        val list = safeCall { if (isStaff) backendApi.getAllInformes() else backendApi.getMyInformes() }
        if (list != null) _reports.value = list.map { it.toEntity() }
    }

    suspend fun refreshQuestions(oaCode: String) {
        val list = safeCall { backendApi.getPreguntas(oaCode) } ?: return
        _questions.update { it + (oaCode to list.map { dto -> dto.toEntity() }) }
    }

    suspend fun refreshConfig(oaCode: String) {
        val res = safeCall { backendApi.getConfig(oaCode) } ?: return
        val body = res.body()
        if (res.isSuccessful && body != null) {
            _configs.update { it + (oaCode to body.toEntity()) }
        }
    }

    // ---------------- Escrituras (lanzan BackendException con mensaje legible) ----------------
    suspend fun insertOA(oa: CurricularOAEntity) {
        call { backendApi.createObjetivo(oa.toRequest()) }
        refreshOAs()
    }

    suspend fun updateOaStatus(oa: CurricularOAEntity) {
        call { backendApi.updateObjetivo(oa.id.toLong(), oa.toRequest()) }
        refreshOAs()
    }

    suspend fun insertQuestion(question: QuestionEntity) {
        call { backendApi.createPregunta(question.toRequest()) }
        refreshQuestions(question.oaCode)
    }

    suspend fun saveEvaluationConfig(config: EvaluationConfigEntity) {
        val saved = call { backendApi.saveConfig(config.oaCode, config.toRequest()) }
        _configs.update { it + (config.oaCode to saved.toEntity()) }
    }

    suspend fun saveStudentAttempt(attempt: StudentAttemptEntity) {
        call { backendApi.createIntento(attempt.toRequest()) }
        refreshAttempts()
    }

    suspend fun saveReport(report: PedagogicalReportEntity) {
        call { backendApi.createInforme(report.toRequest()) }
        refreshReports()
    }

    // ---------------- Consultas por clave ----------------
    fun getQuestionsForOa(oaCode: String): Flow<List<QuestionEntity>> =
        _questions.map { it[oaCode].orEmpty() }.onStart { refreshQuestions(oaCode) }

    fun getConfigForOa(oaCode: String): Flow<EvaluationConfigEntity?> =
        _configs.map { it[oaCode] }.onStart { refreshConfig(oaCode) }

    fun getAttemptsForStudent(studentUsername: String, oaCode: String): Flow<List<StudentAttemptEntity>> =
        _attempts.map { list -> list.filter { it.studentUsername == studentUsername && it.oaCode == oaCode } }
            .onStart { refreshAttempts() }

    fun getReportsForStudent(username: String): Flow<List<PedagogicalReportEntity>> =
        _reports.map { list -> list.filter { it.studentUsername == username } }

    // ---------------- API externa ----------------
    suspend fun getExternalPosts(): List<Post> = apiService.getPosts()

    // ---------------- Panel de objetivos (compatibilidad con TeacherScreen) ----------------
    suspend fun getBackendObjetivos(): List<ObjetivoDto> = call { backendApi.getObjetivos() }
    suspend fun createBackendObjetivo(oa: ObjetivoDto): ObjetivoDto = call { backendApi.createObjetivo(oa.toRequest()) }
    suspend fun updateBackendObjetivo(id: Long, oa: ObjetivoDto): ObjetivoDto =
        call { backendApi.updateObjetivo(id, oa.toRequest()) }
    suspend fun deleteBackendObjetivo(id: Long): Boolean = call { backendApi.deleteObjetivo(id) }.isSuccessful

    // ---------------- Utilidades de red ----------------
    private suspend fun <T> safeCall(block: suspend () -> T): T? =
        try {
            block()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            null
        }

    private suspend fun <T> call(block: suspend () -> T): T =
        try {
            block()
        } catch (e: CancellationException) {
            throw e
        } catch (e: HttpException) {
            throw e.toBackendException()
        } catch (e: IOException) {
            throw BackendException("No se pudo conectar con el servidor. Revisa tu conexión y que el Gateway esté activo.")
        }

    private fun HttpException.toBackendException(): BackendException {
        val raw = try { response()?.errorBody()?.string() } catch (e: Exception) { null }
        val parsed = try { gson.fromJson(raw, ApiErrorDto::class.java) } catch (e: Exception) { null }
        val fields = parsed?.fields.orEmpty()
        val message = when {
            fields.isNotEmpty() -> fields.values.joinToString("\n")
            !parsed?.message.isNullOrBlank() -> parsed?.message.orEmpty()
            code() == 401 -> "Sesión no válida o credenciales incorrectas."
            code() == 403 -> "No tienes permisos para esta operación."
            else -> "Error del servidor (${code()})."
        }
        return BackendException(message, code(), fields)
    }
}