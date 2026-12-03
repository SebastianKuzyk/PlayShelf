package pl.sebastiankuzyk.playshelf.domain

data class Account(
    val id: Long,
    val email: String,
    val displayName: String
)

enum class AuthError {
    InvalidEmail,
    ShortPassword,
    PasswordMismatch,
    EmptyName,
    EmailTaken,
    BadCredentials
}

sealed interface AuthResult {
    data object Ok : AuthResult
    data class Err(val error: AuthError) : AuthResult
}
