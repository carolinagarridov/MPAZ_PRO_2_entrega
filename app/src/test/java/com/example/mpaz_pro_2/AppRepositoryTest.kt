package com.example.mpaz_pro_2

import com.example.mpaz_pro_2.data.local.*
import com.example.mpaz_pro_2.data.model.*
import com.example.mpaz_pro_2.data.remote.ApiService
import com.example.mpaz_pro_2.data.remote.BackendApiService
import com.example.mpaz_pro_2.data.remote.TokenStore
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import retrofit2.Response

class AppRepositoryTest : StringSpec({
    val sessionDao = mockk<SessionDao>(relaxed = true)
    val profileDao = mockk<LocalProfileDao>(relaxed = true)
    val externalApi = mockk<ApiService>()
    val backendApi = mockk<BackendApiService>()

    val repository = AppRepository(sessionDao, profileDao, externalApi, backendApi)

    "getExternalPosts retorna circulares simuladas" {
        val posts = listOf(Post(1, 1, "Circular", "Detalle"))
        coEvery { externalApi.getPosts() } returns posts
        repository.getExternalPosts() shouldContainExactly posts
    }

    "operaciones CRUD de objetivos delegan en el Gateway" {
        val oa = ObjetivoDto(1L, "Matemática", "OA02", "Conteo", "Unidad 1", "Desc", "PUBLICADO")
        coEvery { backendApi.getObjetivos() } returns listOf(oa)
        coEvery { backendApi.createObjetivo(any()) } returns oa
        coEvery { backendApi.updateObjetivo(1L, any()) } returns oa.copy(status = "AUTORIZADO")
        coEvery { backendApi.deleteObjetivo(1L) } returns Response.success(Unit)

        repository.getBackendObjetivos() shouldContainExactly listOf(oa)
        repository.createBackendObjetivo(oa) shouldBe oa
        repository.updateBackendObjetivo(1L, oa).status shouldBe "AUTORIZADO"
        repository.deleteBackendObjetivo(1L) shouldBe true
    }

    "login guarda el token en memoria y la sesión en Room" {
        val response = AuthResponseDto(
            token = "jwt-123", tokenType = "Bearer", expiresInMinutes = 120,
            user = UserDto(1L, "profe1", "Profesor Uno", "DOCENTE")
        )
        coEvery { backendApi.login(any()) } returns response
        coEvery { profileDao.get(any()) } returns null

        val user = repository.login("profe1", "clave123")

        user.username shouldBe "profe1"
        user.role shouldBe "DOCENTE"
        TokenStore.token shouldBe "jwt-123"
        coVerify { sessionDao.save(any()) }
    }

    "logout limpia token y sesión local" {
        repository.logout()
        TokenStore.token shouldBe null
        coVerify { sessionDao.clear() }
    }
})