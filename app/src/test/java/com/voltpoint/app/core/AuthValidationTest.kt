package com.voltpoint.app.core

import com.voltpoint.app.core.validation.AuthValidation
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class AuthValidationTest {

    @Test
    fun `email is normalized like on server`() {
        assertEquals("olena.k@example.com", AuthValidation.normalizeEmail("  Olena.K@Example.COM "))
        assertNull(AuthValidation.validateEmail("  Olena.K@Example.COM "))
    }

    @Test
    fun `invalid emails are rejected`() {
        listOf("", "   ", "plain", "a@b", "@example.com", "a b@example.com", "a@-example.com", "олена@приклад.укр")
            .forEach { assertNotNull("очікувалась помилка для «$it»", AuthValidation.validateEmail(it)) }
        assertEquals("Введіть email", AuthValidation.validateEmail(" "))
        assertEquals(
            "Email може містити лише латинські літери, цифри та символи",
            AuthValidation.validateEmail("олена@example.com"),
        )
    }

    @Test
    fun `email longer than 255 characters is rejected`() {
        assertNotNull(AuthValidation.validateEmail("a".repeat(250) + "@example.com"))
    }

    @Test
    fun `new password must contain 8 to 128 characters and not only spaces`() {
        assertEquals("Пароль має містити щонайменше 8 символів", AuthValidation.validateNewPassword("1234567"))
        assertNull(AuthValidation.validateNewPassword("12345678"))
        assertNotNull(AuthValidation.validateNewPassword("x".repeat(129)))
        assertNotNull(AuthValidation.validateNewPassword(" ".repeat(10)))
        assertEquals("Введіть пароль", AuthValidation.validateNewPassword(""))
    }

    @Test
    fun `password confirmation must match`() {
        assertEquals("Паролі не збігаються", AuthValidation.validatePasswordConfirmation("password1", "password2"))
        assertEquals("Повторіть пароль", AuthValidation.validatePasswordConfirmation("password1", ""))
        assertNull(AuthValidation.validatePasswordConfirmation("password1", "password1"))
    }

    @Test
    fun `name is cleaned and limited`() {
        assertEquals("Олена Коваль", AuthValidation.cleanName("  Олена   Коваль "))
        assertEquals("Введіть ім'я", AuthValidation.validateName("   "))
        assertNotNull(AuthValidation.validateName("я".repeat(101)))
        assertNull(AuthValidation.validateName("я".repeat(100)))
    }

    @Test
    fun `login checks only presence of values`() {
        assertEquals("Введіть email", AuthValidation.validateLoginEmail(""))
        assertNull(AuthValidation.validateLoginEmail("not-an-email"))
        assertEquals("Введіть пароль", AuthValidation.validateLoginPassword(""))
        assertNull(AuthValidation.validateLoginPassword("short"))
    }
}
