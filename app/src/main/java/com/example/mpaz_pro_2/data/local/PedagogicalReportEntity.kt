package com.example.mpaz_pro_2.data.local

import com.example.mpaz_pro_2.utils.DateUtils

/** Modelo en memoria; los informes se guardan en el servicio "report" (MySQL). */
data class PedagogicalReportEntity(
    val id: Int = 0,
    val studentUsername: String,
    val studentName: String = "",
    val subject: String = "",
    val oaCode: String = "",
    val globalScore: Int = 0,
    val strengths: String = "",
    val reinforcementAreas: String = "",
    val teacherObservations: String = "",
    val validationDate: String = DateUtils.today()
)