package com.team5.movieguide

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.auth.UserProfileChangeRequest
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

internal enum class Form { LOGIN, REGISTER, RESET, VERIFY }

internal class AccountSession(private val auth: FirebaseAuth, private val sync: () -> Unit) {
    // Complete registration even if the account tab leaves composition during the request.
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    var form by mutableStateOf(if (auth.currentUser?.isEmailVerified == false) Form.VERIFY else Form.LOGIN)
        private set
    var busy by mutableStateOf(false)
        private set
    var notice by mutableStateOf("")
        private set
    var cooldown by mutableStateOf(0)
        private set
    val address get() = auth.currentUser?.email.orEmpty()

    fun switchTo(next: Form) {
        if (busy) return
        form = next
        notice = ""
    }

    fun signOut() {
        if (busy) return
        auth.signOut()
        sync()
        switchTo(Form.LOGIN)
    }

    private fun request(action: suspend () -> String) {
        if (busy) return
        busy = true
        notice = ""
        scope.launch {
            try {
                notice = action()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                notice = when (e) {
                    is FirebaseNetworkException -> "Нет связи с сервером. Проверьте интернет и повторите."
                    is FirebaseTooManyRequestsException -> "Слишком много попыток. Попробуйте позже."
                    is FirebaseAuthWeakPasswordException -> "Выберите более сложный пароль."
                    is FirebaseAuthUserCollisionException -> "Не удалось создать аккаунт. Попробуйте войти или восстановить пароль."
                    is FirebaseAuthInvalidUserException -> if (form == Form.RESET) RESET_SENT else "Проверьте почту и пароль."
                    else -> if (form == Form.VERIFY) "Не удалось выполнить запрос. Повторите или войдите заново."
                            else "Не удалось выполнить запрос. Проверьте данные и повторите."
                }
            } finally {
                if (auth.currentUser == null && form == Form.VERIFY) form = Form.LOGIN
                sync()
                busy = false
            }
        }
    }

    private fun startCooldown() {
        cooldown = 60
        scope.launch {
            while (cooldown > 0) {
                delay(1000)
                cooldown--
            }
        }
    }

    private suspend fun sendVerification(): String {
        checkNotNull(auth.currentUser).sendEmailVerification().await()
        startCooldown()
        return "Письмо отправлено. Проверьте входящие и папку «Спам»."
    }

    fun resend() {
        if (cooldown == 0 && form == Form.VERIFY) request { sendVerification() }
    }

    fun submit(email: String, password: String, name: String) = request {
        when (form) {
            Form.LOGIN -> {
                val user = checkNotNull(auth.signInWithEmailAndPassword(email, password).await().user)
                if (!user.isEmailVerified) form = Form.VERIFY
                ""
            }
            Form.REGISTER -> {
                require(passwordStrength(password) != Strength.WEAK && name.length in 2..60)
                val user = checkNotNull(auth.createUserWithEmailAndPassword(email, password).await().user)
                form = Form.VERIFY
                val profile = UserProfileChangeRequest.Builder().setDisplayName(name).build()
                val warning = try {
                    user.updateProfile(profile).await()
                    ""
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    "Имя не сохранилось. "
                }
                warning + if (cooldown == 0) sendVerification() else "Запросите письмо после паузы."
            }
            Form.RESET -> {
                if (cooldown == 0) {
                    auth.sendPasswordResetEmail(email).await()
                    startCooldown()
                }
                RESET_SENT
            }
            Form.VERIFY -> {
                val user = checkNotNull(auth.currentUser)
                user.reload().await()
                if (auth.currentUser?.isEmailVerified == true) "" else "Почта ещё не подтверждена."
            }
        }
    }

    private companion object {
        const val RESET_SENT = "Если аккаунт существует, на почту придёт ссылка для смены пароля."
    }
}
