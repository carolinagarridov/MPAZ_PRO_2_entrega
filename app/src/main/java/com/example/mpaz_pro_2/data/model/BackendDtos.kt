package com.example.mpaz_pro_2.data.model

// ---------- auth ----------
data class LoginRequestDto(val username: String, val password: String)

data class RegisterRequestDto(val username: String, val name: String, val password: String, val role: String)

data class UserDto(val id: Long? = null, val username: String, val name: String, val role: String)

data class AuthResponseDto(
    val token: String,
    val tokenType: String? = null,
    val expiresInMinutes: Long,
    val user: UserDto
)

// ---------- curriculum ----------
/** Cuerpo para crear/editar un OA (sin id ni campos de solo lectura). ObjetivoDto ya existía. */
data class ObjetivoRequestDto(
    val subject: String,
    val oaCode: String,
    val oaTitle: String,
    val unit: String,
    val description: String,
    val status: String
)

data class PreguntaDto(
    val id: Long? = null,
    val oaCode: String,
    val questionText: String,
    val challengeType: String? = null,
    val optionA: String,
    val optionB: String,
    val optionC: String? = null,
    val correctAnswer: String,
    val explanation: String? = null
)

data class PreguntaRequestDto(
    val oaCode: String,
    val questionText: String,
    val optionA: String,
    val optionB: String,
    val optionC: String,
    val correctAnswer: String,
    val explanation: String
)

// ---------- evaluation ----------
data class ConfigDto(
    val id: Long? = null,
    val oaCode: String,
    val maxAttempts: Int,
    val startDate: String,
    val endDate: String,
    val graded: Boolean,
    val enabled: Boolean,
    val teacherName: String? = null
)

data class ConfigRequestDto(
    val maxAttempts: Int,
    val startDate: String,
    val endDate: String,
    val graded: Boolean,
    val enabled: Boolean,
    val teacherName: String
)

data class IntentoDto(
    val id: Long? = null,
    val studentUsername: String,
    val oaCode: String,
    val attemptNumber: Int,
    val score: Int,
    val totalQuestions: Int,
    val correctAnswersCount: Int,
    val attemptedAt: String,
    val answersSummary: String? = null
)

/** El estudiante y el número de intento los decide el servidor a partir del JWT. */
data class IntentoRequestDto(
    val oaCode: String,
    val score: Int,
    val totalQuestions: Int,
    val correctAnswersCount: Int,
    val answersSummary: String
)

// ---------- report ----------
data class InformeDto(
    val id: Long? = null,
    val studentUsername: String,
    val studentName: String? = null,
    val subject: String? = null,
    val oaCode: String? = null,
    val globalScore: Int,
    val strengths: String? = null,
    val reinforcementAreas: String? = null,
    val teacherObservations: String? = null,
    val validationDate: String? = null
)

data class InformeRequestDto(
    val studentUsername: String,
    val studentName: String,
    val subject: String,
    val oaCode: String,
    val globalScore: Int,
    val strengths: String,
    val reinforcementAreas: String,
    val teacherObservations: String,
    val validationDate: String
)

// ---------- errores del backend ----------
data class ApiErrorDto(val message: String? = null, val fields: Map<String, String>? = null)