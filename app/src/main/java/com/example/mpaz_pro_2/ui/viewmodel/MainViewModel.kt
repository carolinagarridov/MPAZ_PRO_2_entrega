package com.example.mpaz_pro_2.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.mpaz_pro_2.data.local.*
import com.example.mpaz_pro_2.data.model.ObjetivoDto
import com.example.mpaz_pro_2.data.model.Post
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class MainViewModel(private val repository: AppRepository) : ViewModel() {

    // Objetivos de Aprendizaje (vienen del curriculum-service vía Gateway)
    val allOAs: StateFlow<List<CurricularOAEntity>> = repository.allOAs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val authorizedOAs: StateFlow<List<CurricularOAEntity>> = repository.authorizedOAs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val publishedOAs: StateFlow<List<CurricularOAEntity>> = repository.publishedOAs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Estudiantes, intentos e informes (auth, evaluation y report services)
    val allStudents: StateFlow<List<UserEntity>> = repository.allStudents
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allReports: StateFlow<List<PedagogicalReportEntity>> = repository.allReports
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allAttempts: StateFlow<List<StudentAttemptEntity>> = repository.allAttempts
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // ----------------------------------------------------
    // Estados remotos (API externa + panel de objetivos del Gateway)
    // ----------------------------------------------------

    private val _postList = MutableStateFlow<List<Post>>(emptyList())
    val postList: StateFlow<List<Post>> = _postList.asStateFlow()

    private val _backendObjetivos = MutableStateFlow<List<ObjetivoDto>>(emptyList())
    val backendObjetivos: StateFlow<List<ObjetivoDto>> = _backendObjetivos.asStateFlow()

    private val _backendStatusMsg = MutableStateFlow<String?>(null)
    val backendStatusMsg: StateFlow<String?> = _backendStatusMsg.asStateFlow()

    init {
        fetchPosts()
        // Los endpoints del Gateway exigen token: se cargan cuando existe una sesión activa.
        viewModelScope.launch {
            repository.session.collect { session ->
                if (session != null) loadBackendObjetivos()
            }
        }
    }

    // ----------------------------------------------------
    // Consultas específicas
    // ----------------------------------------------------

    fun getQuestionsForOa(oaCode: String): Flow<List<QuestionEntity>> = repository.getQuestionsForOa(oaCode)

    fun getConfigForOa(oaCode: String): Flow<EvaluationConfigEntity?> = repository.getConfigForOa(oaCode)

    suspend fun getUserByUsername(username: String): UserEntity? = repository.getUserByUsername(username)

    fun getReportsForStudent(studentUsername: String): Flow<List<PedagogicalReportEntity>> =
        repository.getReportsForStudent(studentUsername)

    fun getAttemptsForStudent(studentUsername: String, oaCode: String): Flow<List<StudentAttemptEntity>> =
        repository.getAttemptsForStudent(studentUsername, oaCode)

    // ----------------------------------------------------
    // Guardado y actualización (ahora hacen red: los errores se muestran, no cierran la app)
    // ----------------------------------------------------

    private fun launchSafe(block: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                block()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _backendStatusMsg.value = e.message ?: "Ocurrió un error inesperado."
            }
        }
    }

    fun updateOaStatus(oa: CurricularOAEntity) = launchSafe { repository.updateOaStatus(oa) }

    fun createOa(oa: CurricularOAEntity) = launchSafe { repository.insertOA(oa) }

    fun saveQuestion(question: QuestionEntity) = launchSafe { repository.insertQuestion(question) }

    fun saveEvaluationConfig(config: EvaluationConfigEntity) = launchSafe { repository.saveEvaluationConfig(config) }

    fun saveStudentAttempt(attempt: StudentAttemptEntity) = launchSafe { repository.saveStudentAttempt(attempt) }

    fun saveReport(report: PedagogicalReportEntity) = launchSafe { repository.saveReport(report) }

    // ----------------------------------------------------
    // Operaciones de red (API externa y panel de objetivos)
    // ----------------------------------------------------

    fun fetchPosts() {
        viewModelScope.launch {
            try {
                _postList.value = repository.getExternalPosts()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    fun loadBackendObjetivos() {
        viewModelScope.launch {
            try {
                _backendObjetivos.value = repository.getBackendObjetivos()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _backendStatusMsg.value = e.message ?: "Sin conexión con el API Gateway (puerto 8080)"
            }
        }
    }

    fun addBackendObjetivo(subject: String, code: String, title: String, desc: String) {
        viewModelScope.launch {
            try {
                val nuevo = ObjetivoDto(subject = subject, oaCode = code, oaTitle = title, description = desc)
                repository.createBackendObjetivo(nuevo)
                _backendStatusMsg.value = "OA creado en Spring Boot"
                loadBackendObjetivos()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _backendStatusMsg.value = "Error al crear: ${e.message}"
            }
        }
    }

    fun toggleStatusBackendObjetivo(oa: ObjetivoDto) {
        val id = oa.id ?: return
        viewModelScope.launch {
            try {
                val nuevoEstado = if (oa.status == "PUBLICADO") "AUTORIZADO" else "PUBLICADO"
                repository.updateBackendObjetivo(id, oa.copy(status = nuevoEstado))
                _backendStatusMsg.value = "Actualizado a $nuevoEstado"
                loadBackendObjetivos()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _backendStatusMsg.value = "Error al actualizar: ${e.message}"
            }
        }
    }

    fun removeBackendObjetivo(id: Long) {
        viewModelScope.launch {
            try {
                if (repository.deleteBackendObjetivo(id)) {
                    _backendStatusMsg.value = "OA eliminado del servidor"
                    loadBackendObjetivos()
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _backendStatusMsg.value = "Error al eliminar: ${e.message}"
            }
        }
    }
}