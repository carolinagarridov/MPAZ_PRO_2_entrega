package com.example.mpaz_pro_2.data

import com.example.mpaz_pro_2.data.local.*
import com.example.mpaz_pro_2.data.model.*

// DTO (servidor) <-> modelos de la app. Mantienen intactas las pantallas.

fun UserDto.toEntity(imageUri: String? = null) = UserEntity(username, name, role, imageUri)

fun ObjetivoDto.toEntity() = CurricularOAEntity(
    id = (id ?: 0L).toInt(), subject = subject, oaCode = oaCode, oaTitle = oaTitle,
    unit = unit, description = description, status = status
)

fun ObjetivoDto.toRequest() = ObjetivoRequestDto(subject, oaCode, oaTitle, unit, description, status)

fun CurricularOAEntity.toRequest() = ObjetivoRequestDto(subject, oaCode, oaTitle, unit, description, status)

fun PreguntaDto.toEntity() = QuestionEntity(
    id = (id ?: 0L).toInt(), oaCode = oaCode, questionText = questionText,
    challengeType = challengeType ?: "SELECCION", optionA = optionA, optionB = optionB,
    optionC = optionC ?: "", correctAnswer = correctAnswer, explanation = explanation ?: ""
)

fun QuestionEntity.toRequest() = PreguntaRequestDto(
    oaCode, questionText, optionA, optionB, optionC, correctAnswer, explanation
)

fun ConfigDto.toEntity() = EvaluationConfigEntity(
    id = (id ?: 0L).toInt(), oaCode = oaCode, maxAttempts = maxAttempts, startDate = startDate,
    endDate = endDate, isGraded = graded, isEnabled = enabled, teacherName = teacherName ?: ""
)

fun EvaluationConfigEntity.toRequest() = ConfigRequestDto(
    maxAttempts, startDate, endDate, isGraded, isEnabled, teacherName
)

fun IntentoDto.toEntity() = StudentAttemptEntity(
    id = (id ?: 0L).toInt(), studentUsername = studentUsername, oaCode = oaCode,
    attemptNumber = attemptNumber, score = score, totalQuestions = totalQuestions,
    correctAnswersCount = correctAnswersCount,
    timestamp = attemptedAt.replace('T', ' ').take(16),
    answersSummary = answersSummary ?: ""
)

fun StudentAttemptEntity.toRequest() = IntentoRequestDto(
    oaCode, score, totalQuestions, correctAnswersCount, answersSummary
)

fun InformeDto.toEntity() = PedagogicalReportEntity(
    id = (id ?: 0L).toInt(), studentUsername = studentUsername, studentName = studentName ?: "",
    subject = subject ?: "", oaCode = oaCode ?: "", globalScore = globalScore,
    strengths = strengths ?: "", reinforcementAreas = reinforcementAreas ?: "",
    teacherObservations = teacherObservations ?: "", validationDate = validationDate ?: ""
)

fun PedagogicalReportEntity.toRequest() = InformeRequestDto(
    studentUsername, studentName, subject, oaCode, globalScore, strengths,
    reinforcementAreas, teacherObservations, validationDate
)