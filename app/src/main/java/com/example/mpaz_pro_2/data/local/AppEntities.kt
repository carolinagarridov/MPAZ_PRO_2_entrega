package com.example.mpaz_pro_2.data.local

import com.example.mpaz_pro_2.utils.DateUtils

// Modelos en memoria con los MISMOS nombres de antes, para no tocar las pantallas.
// Los datos viven en MySQL (microservicios); Room ya no los almacena.

data class CurricularOAEntity(
    val id: Int = 0,
    val subject: String,
    val oaCode: String,
    val oaTitle: String,
    val unit: String = "Unidad 1",
    val eje: String = "Eje Curricular Base",
    val description: String,
    val status: String = "BORRADOR", // "BORRADOR", "EN_REVISION", "AUTORIZADO", "PUBLICADO", "DESHABILITADO"
    val utpResponsible: String = "Jefatura UTP",
    val lastModified: String = DateUtils.now()
)

data class QuestionEntity(
    val id: Int = 0,
    val oaCode: String,
    val questionText: String,
    val challengeType: String = "SELECCION",
    val optionA: String,
    val optionB: String,
    val optionC: String,
    val correctAnswer: String, // "A", "B", "C"
    val explanation: String
)

data class EvaluationConfigEntity(
    val id: Int = 0,
    val oaCode: String,
    val maxAttempts: Int = 3,
    val startDate: String = DateUtils.today(),
    val endDate: String = "2027-12-31",
    val isGraded: Boolean = true,
    val isEnabled: Boolean = true,
    val teacherName: String = "Docente Marcela Paz"
)

data class StudentAttemptEntity(
    val id: Int = 0,
    val studentUsername: String,
    val oaCode: String,
    val attemptNumber: Int,
    val score: Int,
    val totalQuestions: Int = 2,
    val correctAnswersCount: Int,
    val timestamp: String, // "YYYY-MM-DD HH:MM"
    val answersSummary: String
)