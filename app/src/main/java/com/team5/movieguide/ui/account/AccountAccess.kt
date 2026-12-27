package com.team5.movieguide.ui.account

import android.util.Patterns
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.team5.movieguide.Form
import com.team5.movieguide.MovieGuideApp
import com.team5.movieguide.Strength
import com.team5.movieguide.passwordStrength

@Composable
internal fun AccountAccess(app: MovieGuideApp) {
    val session = app.session
    if (session == null) {
        Surface(shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surfaceContainerLow) {
            Row(Modifier.fillMaxWidth().padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Person, null, Modifier.size(28.dp), tint = MaterialTheme.colorScheme.primary)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Гостевой режим", fontWeight = FontWeight.SemiBold)
                    Text("В этой сборке вход через Firebase не настроен. Ваш список и оценки сохраняются на устройстве.",
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        return
    }
    if (app.container.suffix.isNotEmpty()) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Почта подтверждена", Modifier.padding(vertical = 12.dp))
            TextButton(onClick = session::signOut, enabled = !session.busy) { Text("Выйти") }
        }
        return
    }

    val form = session.form
    val register = form == Form.REGISTER
    val verify = form == Form.VERIFY
    val reset = form == Form.RESET
    val enabled = !session.busy
    var email by remember { mutableStateOf("") }
    var name by remember(form) { mutableStateOf("") }
    var password by remember(form) { mutableStateOf("") }
    var repeat by remember(form) { mutableStateOf("") }
    val validEmail = Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches()
    val strength = passwordStrength(password)
    val valid = when (form) {
        Form.REGISTER -> validEmail && name.trim().length in 2..60 &&
            strength != Strength.WEAK && password == repeat
        Form.LOGIN -> validEmail && password.isNotEmpty()
        Form.RESET -> validEmail && session.cooldown == 0
        Form.VERIFY -> true
    }

    Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(when (form) {
                Form.LOGIN -> "Вход в KOR"
                Form.REGISTER -> "Создание аккаунта"
                Form.RESET -> "Восстановление пароля"
                Form.VERIFY -> "Подтвердите почту"
            }, style = MaterialTheme.typography.titleLarge)
            if (verify) {
                Text("Аккаунт создан. Откройте ссылку из письма на ${session.address}, затем нажмите «Проверить».")
            } else {
                if (register) {
                    OutlinedTextField(name, { name = it.take(60) }, Modifier.fillMaxWidth(),
                        enabled = enabled, label = { Text("Имя и фамилия") }, singleLine = true,
                        isError = name.isNotEmpty() && name.trim().length < 2)
                }
                OutlinedTextField(email, { email = it }, Modifier.fillMaxWidth(),
                    enabled = enabled, label = { Text("Электронная почта") }, singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    isError = email.isNotEmpty() && !validEmail)
                if (email.isNotEmpty() && !validEmail) Text("Укажите адрес в формате name@example.com")
                if (!reset) SecretField("Пароль", password, enabled) { password = it }
                if (register) {
                    val (rating, tint) = when (strength) {
                        Strength.WEAK -> "Слабый" to MaterialTheme.colorScheme.error
                        Strength.MEDIUM -> "Средний" to Color(0xFFC48A00)
                        Strength.STRONG -> "Надёжный" to Color(0xFF27955B)
                    }
                    if (password.isNotEmpty()) {
                        LinearProgressIndicator(progress = { (strength.ordinal + 1) / 3f },
                            modifier = Modifier.fillMaxWidth(), color = tint)
                        Text("Надёжность пароля · $rating")
                    }
                    Text("12–128 символов, минимум 6 разных. Добавьте заглавную и строчную буквы, цифру и спецсимвол. Лучше использовать 16 и более символов.",
                        style = MaterialTheme.typography.bodySmall)
                    SecretField("Повторите пароль", repeat, enabled) { repeat = it }
                    if (repeat.isNotEmpty() && repeat != password) {
                        Text("Пароли не совпадают", color = MaterialTheme.colorScheme.error)
                    }
                }
            }
            if (session.notice.isNotEmpty()) Text(session.notice)
            if (session.busy) LinearProgressIndicator(Modifier.fillMaxWidth())
            Button(onClick = {
                session.submit(email.trim(), password, name.trim())
                password = ""
                repeat = ""
            }, modifier = Modifier.fillMaxWidth(), enabled = enabled && valid) {
                Text(when (form) {
                    Form.LOGIN -> "Войти"
                    Form.REGISTER -> "Зарегистрироваться"
                    Form.RESET -> "Отправить ссылку"
                    Form.VERIFY -> "Проверить"
                })
            }
            if ((verify || reset) && session.cooldown > 0) Text("Повторная отправка через ${session.cooldown} с")
            if (verify) {
                OutlinedButton(onClick = session::resend, enabled = enabled && session.cooldown == 0) {
                    Text("Отправить письмо ещё раз")
                }
                TextButton(onClick = session::signOut, enabled = enabled) { Text("Сменить аккаунт") }
            } else if (form == Form.LOGIN) {
                OutlinedButton({ session.switchTo(Form.REGISTER) }, Modifier.fillMaxWidth(), enabled) {
                    Text("Создать аккаунт")
                }
                TextButton({ session.switchTo(Form.RESET) }, enabled = enabled) { Text("Забыли пароль?") }
            } else {
                TextButton({ session.switchTo(Form.LOGIN) }, enabled = enabled) { Text("Вернуться ко входу") }
            }
            Text("Сейчас вы гость. У каждого аккаунта свои фильмы и оценки на этом устройстве.",
                style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun SecretField(label: String, value: String, enabled: Boolean, change: (String) -> Unit) {
    var visible by remember { mutableStateOf(false) }
    OutlinedTextField(value, change, Modifier.fillMaxWidth(), enabled = enabled,
        label = { Text(label) }, singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
        visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
        trailingIcon = {
            IconButton(onClick = { visible = !visible }) {
                Icon(if (visible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                    if (visible) "Скрыть пароль" else "Показать пароль")
            }
        })
}
