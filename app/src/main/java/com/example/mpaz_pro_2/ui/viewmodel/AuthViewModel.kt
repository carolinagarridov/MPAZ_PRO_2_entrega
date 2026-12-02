package com.example.mpaz_pro_2.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.mpaz_pro_2.data.local.AppRepository
import com.example.mpaz_pro_2.data.local.UserEntity
import com.example.mpaz_pro_2.data.remote.BackendException
import com.example.mpaz_pro_2.model.ValidationEngine
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AuthUiState(
    val isLoginTab: Boolean = true,
    val usernameInput: String = "",
    val nameInput: String = "",
    val passwordInput: String = "",
    val confirmPasswordInput: String = "",
    val roleInput: String = "ESTUDIANTE",
    val imageUriInput: String? = null,
    val usernameError: String? = null,
    val nameError: String? = null,
    val passwordError: String? = null,
    val confirmPasswordError: String? = null,
    val generalError: String? = null,
    val isLoading: Boolean = false
)

class AuthViewModel(private val repository: AppRepository) : ViewModel() {

    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    fun onTabChanged(isLogin: Boolean) {
        _uiState.update {
            it.copy(
                isLoginTab = isLogin,
                generalError = null,
                usernameError = null,
                passwordError = null,
                nameError = null,
                confirmPasswordError = null
            )
        }
    }

    fun onUsernameChanged(value: String) {
        _uiState.update { it.copy(usernameInput = value, usernameError = null, generalError = null) }
    }

    fun onNameChanged(value: String) {
        _uiState.update { it.copy(nameInput = value, nameError = null, generalError = null) }
    }

    fun onPasswordChanged(value: String) {
        _uiState.update { it.copy(passwordInput = value, passwordError = null, generalError = null) }
    }

    fun onConfirmPasswordChanged(value: String) {
        _uiState.update { it.copy(confirmPasswordInput = value, confirmPasswordError = null, generalError = null) }
    }

    fun onRoleChanged(role: String) {
        _uiState.update { it.copy(roleInput = role) }
    }

    fun onImageSelected(uriPath: String?) {
        _uiState.update { it.copy(imageUriInput = uriPath) }
    }

    fun reset() {
        _uiState.value = AuthUiState()
    }

    /** Cierra la sesión: borra token y sesión local. */
    fun logout() {
        viewModelScope.launch { repository.logout() }
        reset()
    }

    /** El servidor respondió 401 con un token enviado: la sesión expiró. */
    fun onSessionExpired() {
        viewModelScope.launch {
            repository.logout()
            _uiState.value = AuthUiState(generalError = "Tu sesión expiró. Inicia sesión nuevamente.")
        }
    }

    fun login(onSuccess: (UserEntity) -> Unit) {
        val state = _uiState.value
        if (state.usernameInput.isBlank()) {
            _uiState.update { it.copy(usernameError = "Ingrese un nombre de usuario.") }
            return
        }
        if (state.passwordInput.isBlank()) {
            _uiState.update { it.copy(passwordError = "Ingrese su contraseña.") }
            return
        }

        _uiState.update { it.copy(isLoading = true, generalError = null) }

        viewModelScope.launch {
            try {
                val user = repository.login(state.usernameInput, state.passwordInput)
                _uiState.update { it.copy(isLoading = false) }
                onSuccess(user)
            } catch (e: CancellationException) {
                throw e
            } catch (e: BackendException) {
                showBackendError(e)
            } catch (e: Exception) {
                _uiState.update { it.copy(isLoading = false, generalError = "Ocurrió un error inesperado.") }
            }
        }
    }

    fun register(onSuccess: (UserEntity) -> Unit) {
        val state = _uiState.value
        val usernameError = ValidationEngine.validateUsername(state.usernameInput)
        val nameError = ValidationEngine.validateName(state.nameInput)
        val passwordError = ValidationEngine.validatePassword(state.passwordInput)
        val confirmError = ValidationEngine.validatePasswordConfirmation(state.passwordInput, state.confirmPasswordInput)

        if (usernameError != null || nameError != null || passwordError != null || confirmError != null) {
            _uiState.update {
                it.copy(
                    usernameError = usernameError,
                    nameError = nameError,
                    passwordError = passwordError,
                    confirmPasswordError = confirmError
                )
            }
            return
        }

        _uiState.update { it.copy(isLoading = true, generalError = null) }

        viewModelScope.launch {
            try {
                val user = repository.register(
                    username = state.usernameInput,
                    name = state.nameInput,
                    password = state.passwordInput,
                    role = state.roleInput,
                    imageUri = state.imageUriInput
                )
                _uiState.update { it.copy(isLoading = false) }
                onSuccess(user)
            } catch (e: CancellationException) {
                throw e
            } catch (e: BackendException) {
                showBackendError(e)
            } catch (e: Exception) {
                _uiState.update { it.copy(isLoading = false, generalError = "Ocurrió un error inesperado.") }
            }
        }
    }

    /** Errores por campo (400) van bajo su campo; el resto, como mensaje general. */
    private fun showBackendError(e: BackendException) {
        val known = setOf("username", "name", "password")
        _uiState.update {
            it.copy(
                isLoading = false,
                usernameError = e.fields["username"],
                nameError = e.fields["name"],
                passwordError = e.fields["password"],
                generalError = if (e.fields.keys.none { key -> key in known }) e.message else null
            )
        }
    }
}

class AuthViewModelFactory(
    private val repository: AppRepository
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(AuthViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return AuthViewModel(repository) as T
        }
        throw IllegalArgumentException("Clase ViewModel desconocida: ${modelClass.name}")
    }
}