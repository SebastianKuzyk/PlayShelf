package pl.sebastiankuzyk.playshelf.data.auth

import android.content.Context
import android.database.sqlite.SQLiteConstraintException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import pl.sebastiankuzyk.playshelf.data.local.UserDao
import pl.sebastiankuzyk.playshelf.data.local.UserEntity
import pl.sebastiankuzyk.playshelf.domain.Account
import pl.sebastiankuzyk.playshelf.domain.AuthError
import pl.sebastiankuzyk.playshelf.domain.AuthResult

class AuthRepository(
    private val users: UserDao,
    context: Context
) {
    private val session = SessionStore(context)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val _account = MutableStateFlow<Account?>(null)
    val account: StateFlow<Account?> = _account.asStateFlow()
    private val _ready = MutableStateFlow(false)
    val ready: StateFlow<Boolean> = _ready.asStateFlow()

    init {
        scope.launch {
            session.userId.collect { id ->
                if (id == null) {
                    _account.value = null
                    _ready.value = true
                    return@collect
                }
                val user = users.get(id)
                if (user == null) {
                    session.set(null)
                    return@collect
                }
                _account.value = user.toAccount()
                _ready.value = true
            }
        }
    }

    fun currentUserId(): Long = _account.value?.id ?: 0L

    fun logout() {
        session.set(null)
    }

    suspend fun login(email: String, password: String): AuthResult = withContext(Dispatchers.Default) {
        val normalized = normalizeEmail(email) ?: return@withContext AuthResult.Err(AuthError.InvalidEmail)
        if (password.length < 8) return@withContext AuthResult.Err(AuthError.ShortPassword)
        val user = users.findByEmail(normalized) ?: return@withContext AuthResult.Err(AuthError.BadCredentials)
        if (!PasswordHasher.matches(password, user.passwordSalt, user.passwordHash)) {
            return@withContext AuthResult.Err(AuthError.BadCredentials)
        }
        session.set(user.id)
        AuthResult.Ok
    }

    suspend fun register(
        displayName: String,
        email: String,
        password: String,
        confirm: String
    ): AuthResult = withContext(Dispatchers.Default) {
        val name = displayName.trim()
        if (name.isEmpty() || name.length > 40) return@withContext AuthResult.Err(AuthError.EmptyName)
        val normalized = normalizeEmail(email) ?: return@withContext AuthResult.Err(AuthError.InvalidEmail)
        if (password.length < 8) return@withContext AuthResult.Err(AuthError.ShortPassword)
        if (password != confirm) return@withContext AuthResult.Err(AuthError.PasswordMismatch)
        if (users.findByEmail(normalized) != null) return@withContext AuthResult.Err(AuthError.EmailTaken)
        val salt = PasswordHasher.newSalt()
        val hash = PasswordHasher.hash(password, salt)
        val id = try {
            users.insert(
                UserEntity(
                    email = normalized,
                    displayName = name,
                    passwordHash = hash,
                    passwordSalt = salt,
                    createdAt = System.currentTimeMillis()
                )
            )
        } catch (_: SQLiteConstraintException) {
            return@withContext AuthResult.Err(AuthError.EmailTaken)
        }
        session.set(id)
        AuthResult.Ok
    }
}

private fun UserEntity.toAccount(): Account = Account(id = id, email = email, displayName = displayName)

private fun normalizeEmail(value: String): String? {
    val email = value.trim().lowercase()
    if (email.length !in 5..120) return null
    val at = email.indexOf('@')
    val dot = email.lastIndexOf('.')
    if (at <= 0 || dot < at + 2 || dot >= email.length - 1) return null
    if (email.any { it.isWhitespace() }) return null
    return email
}

private class SessionStore(context: Context) {
    private val prefs = context.getSharedPreferences("playshelf_session", Context.MODE_PRIVATE)
    private val _userId = MutableStateFlow(prefs.getLong(KEY, 0L).takeIf { it > 0L })
    val userId: StateFlow<Long?> = _userId.asStateFlow()

    fun set(id: Long?) {
        _userId.value = id?.takeIf { it > 0L }
        prefs.edit().apply {
            val stored = _userId.value
            if (stored == null) remove(KEY) else putLong(KEY, stored)
        }.apply()
    }

    private companion object {
        const val KEY = "user_id"
    }
}
