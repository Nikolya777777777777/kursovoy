package com.voltpoint.app.data.local

import com.voltpoint.app.domain.model.AuthState
import com.voltpoint.app.domain.model.SignOutReason
import com.voltpoint.app.testutil.FakeTokenCipher
import com.voltpoint.app.testutil.InMemoryKeyValueStore
import com.voltpoint.app.testutil.TEST_USER
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SessionStorageTest {
    private val store = InMemoryKeyValueStore()
    private val storage = SessionStorage(store, FakeTokenCipher())

    @Test
    fun `token roundtrip and stored value is not plaintext`() {
        storage.saveToken("eyJ.secret.token")
        assertEquals("eyJ.secret.token", storage.readToken())
        assertFalse(store.values.values.any { it.contains("secret") })
    }

    @Test
    fun `corrupted or undecryptable data is discarded`() {
        store.putString("access_token_encrypted", "bm90LWVuY3J5cHRlZA==")  
        assertNull(storage.readToken())
        assertTrue(store.values.isEmpty())

        store.putString("access_token_encrypted", "%%% not base64 %%%")
        assertNull(storage.readToken())
        assertTrue(store.values.isEmpty())
    }

    @Test
    fun `clear removes token`() {
        storage.saveToken("t")
        storage.clear()
        assertNull(storage.readToken())
    }

    @Test
    fun `session manager restores stored token`() {
        storage.saveToken("persisted")
        val manager = SessionManager(storage)
        assertNull(manager.currentToken())
        assertEquals("persisted", manager.loadStoredToken())
        assertEquals("persisted", manager.currentToken())
    }

    @Test
    fun `stale rejection does not end newer session`() {
        val manager = SessionManager(storage)
        manager.startSession("old-token", TEST_USER)
        manager.startSession("new-token", TEST_USER)  

        assertFalse(manager.invalidate("old-token", SignOutReason.SESSION_EXPIRED))
        assertEquals("new-token", manager.currentToken())
        assertTrue(manager.state.value is AuthState.SignedIn)

        assertTrue(manager.invalidate("new-token", SignOutReason.ACCOUNT_BLOCKED))
        assertEquals(AuthState.SignedOut(SignOutReason.ACCOUNT_BLOCKED), manager.state.value)
        assertNull(storage.readToken())
    }

    @Test
    fun `sign out clears memory and storage`() {
        val manager = SessionManager(storage)
        manager.startSession("token", TEST_USER)
        manager.signOut()
        assertNull(manager.currentToken())
        assertNull(storage.readToken())
        assertEquals(AuthState.SignedOut(), manager.state.value)
    }
}
