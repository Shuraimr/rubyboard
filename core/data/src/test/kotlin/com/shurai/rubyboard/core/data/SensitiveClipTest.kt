// OTP / password guess for unmarked clips. / İşaretsiz kopyalar için OTP / şifre tahmini.
package com.shurai.rubyboard.core.data

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SensitiveClipTest {
    @Test fun otpCodes() {
        assertTrue(SensitiveClip.looksSensitive("482913"))
        assertTrue(SensitiveClip.looksSensitive(" 1234 "))
        assertTrue(SensitiveClip.looksSensitive("482 913"))
        assertTrue(SensitiveClip.looksSensitive("482-913"))
        assertTrue(SensitiveClip.looksSensitive("12345678"))
    }

    @Test fun numbersThatAreNotCodes() {
        assertFalse(SensitiveClip.looksSensitive("2026"))
        assertFalse(SensitiveClip.looksSensitive("123"))
        assertFalse(SensitiveClip.looksSensitive("123456789"))
        assertFalse(SensitiveClip.looksSensitive("+90 532 123 45 67"))
    }

    @Test fun passwords() {
        assertTrue(SensitiveClip.looksSensitive("Hunter2!xyz"))
        assertTrue(SensitiveClip.looksSensitive("pA\$\$w0rd-Ruby"))
    }

    @Test fun ordinaryTextLinksAndMailsAreNot() {
        assertFalse(SensitiveClip.looksSensitive("Toplantı 15:30'da"))
        assertFalse(SensitiveClip.looksSensitive("hello world"))
        assertFalse(SensitiveClip.looksSensitive("password"))
        assertFalse(SensitiveClip.looksSensitive("Abc1!"))
        assertFalse(SensitiveClip.looksSensitive("https://Ornek.org/Rapor/2026?x=1"))
        assertFalse(SensitiveClip.looksSensitive("John.Doe1@Mail.com"))
        assertFalse(SensitiveClip.looksSensitive("Doğrulama kodunuz 482913. Kimseyle paylaşmayın."))
        assertFalse(SensitiveClip.looksSensitive(""))
    }
}
