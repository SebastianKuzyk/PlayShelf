package pl.sebastiankuzyk.playshelf.ui.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import pl.sebastiankuzyk.playshelf.AppContainer
import pl.sebastiankuzyk.playshelf.R
import pl.sebastiankuzyk.playshelf.domain.AuthError
import pl.sebastiankuzyk.playshelf.domain.AuthResult
import pl.sebastiankuzyk.playshelf.ui.components.Wordmark
import pl.sebastiankuzyk.playshelf.ui.theme.ShelfColors

private enum class AuthMode { Login, Register }

@Composable
fun AuthScreen(container: AppContainer) {
    var mode by remember { mutableStateOf(AuthMode.Login) }
    Column(Modifier.fillMaxSize().background(ShelfColors.bg)) {
        Box(Modifier.fillMaxWidth().height(3.dp).background(ShelfColors.accent))
        if (mode == AuthMode.Login) {
            LoginForm(container = container, onRegister = { mode = AuthMode.Register })
        } else {
            RegisterForm(container = container, onLogin = { mode = AuthMode.Login })
        }
    }
}

@Composable
private fun LoginForm(container: AppContainer, onRegister: () -> Unit) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<AuthError?>(null) }
    var loading by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    AuthColumn {
        Wordmark()
        Spacer(Modifier.height(8.dp))
        Text(stringResource(R.string.login_title), color = ShelfColors.text, fontWeight = FontWeight.Black, fontSize = 28.sp)
        Text(stringResource(R.string.login_subtitle), color = ShelfColors.muted, fontSize = 14.sp, lineHeight = 20.sp)
        Spacer(Modifier.height(24.dp))
        ShelfField(email, { email = it }, stringResource(R.string.login_email), KeyboardType.Email)
        Spacer(Modifier.height(12.dp))
        ShelfField(password, { password = it }, stringResource(R.string.login_password), KeyboardType.Password, secret = true)
        AuthErrorText(error)
        Spacer(Modifier.height(16.dp))
        AccentButton(stringResource(R.string.login_submit), enabled = !loading) {
            loading = true
            error = null
            scope.launch {
                when (val result = container.auth.login(email, password)) {
                    AuthResult.Ok -> Unit
                    is AuthResult.Err -> error = result.error
                }
                loading = false
            }
        }
        TextButton(onClick = onRegister, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.login_go_register), color = ShelfColors.muted)
        }
    }
}

@Composable
private fun RegisterForm(container: AppContainer, onLogin: () -> Unit) {
    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<AuthError?>(null) }
    var loading by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    AuthColumn {
        Wordmark()
        Spacer(Modifier.height(8.dp))
        Text(stringResource(R.string.register_title), color = ShelfColors.text, fontWeight = FontWeight.Black, fontSize = 28.sp)
        Spacer(Modifier.height(24.dp))
        ShelfField(name, { name = it }, stringResource(R.string.register_name), KeyboardType.Text)
        Spacer(Modifier.height(12.dp))
        ShelfField(email, { email = it }, stringResource(R.string.login_email), KeyboardType.Email)
        Spacer(Modifier.height(12.dp))
        ShelfField(password, { password = it }, stringResource(R.string.login_password), KeyboardType.Password, secret = true)
        Spacer(Modifier.height(12.dp))
        ShelfField(confirm, { confirm = it }, stringResource(R.string.register_password_again), KeyboardType.Password, secret = true)
        AuthErrorText(error)
        Spacer(Modifier.height(16.dp))
        AccentButton(stringResource(R.string.register_submit), enabled = !loading) {
            loading = true
            error = null
            scope.launch {
                when (val result = container.auth.register(name, email, password, confirm)) {
                    AuthResult.Ok -> Unit
                    is AuthResult.Err -> error = result.error
                }
                loading = false
            }
        }
        TextButton(onClick = onLogin, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.register_go_login), color = ShelfColors.muted)
        }
    }
}

@Composable
private fun AuthColumn(content: @Composable () -> Unit) {
    Column(
        Modifier
            .fillMaxSize()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 28.dp)
    ) {
        content()
    }
}

@Composable
private fun ShelfField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    keyboard: KeyboardType,
    secret: Boolean = false
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        singleLine = true,
        visualTransformation = if (secret) PasswordVisualTransformation() else androidx.compose.ui.text.input.VisualTransformation.None,
        keyboardOptions = KeyboardOptions(keyboardType = keyboard),
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = ShelfColors.text,
            unfocusedTextColor = ShelfColors.text,
            focusedBorderColor = ShelfColors.accent,
            unfocusedBorderColor = ShelfColors.line,
            cursorColor = ShelfColors.accent,
            focusedLabelColor = ShelfColors.muted,
            unfocusedLabelColor = ShelfColors.muted,
            focusedContainerColor = ShelfColors.surface,
            unfocusedContainerColor = ShelfColors.surface
        )
    )
}

@Composable
private fun AuthErrorText(error: AuthError?) {
    if (error == null) return
    val text = when (error) {
        AuthError.InvalidEmail -> R.string.auth_error_email
        AuthError.ShortPassword -> R.string.auth_error_password
        AuthError.PasswordMismatch -> R.string.auth_error_mismatch
        AuthError.EmptyName -> R.string.auth_error_name
        AuthError.EmailTaken -> R.string.auth_error_taken
        AuthError.BadCredentials -> R.string.auth_error_credentials
    }
    Spacer(Modifier.height(10.dp))
    Text(stringResource(text), color = ShelfColors.accent, fontSize = 13.sp)
}

@Composable
private fun AccentButton(label: String, enabled: Boolean, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.fillMaxWidth().height(48.dp),
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = ShelfColors.accent,
            contentColor = ShelfColors.text,
            disabledContainerColor = ShelfColors.surfaceHigh,
            disabledContentColor = ShelfColors.muted
        )
    ) {
        Text(label, fontWeight = FontWeight.Bold)
    }
}
