package com.example

import com.example.config.AppUpdateConfig
import com.example.data.remote.AppUpdateManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppUpdateManagerTest {

    @Test
    fun repoSlugValidation_acceptsValidAndRejectsInvalid() {
        assertTrue(AppUpdateConfig.isValidRepoSlug("chandan/autosaathi"))
        assertTrue(AppUpdateConfig.isValidRepoSlug("https://github.com/chandan/AutoSaathi-App/"))
        assertFalse(AppUpdateConfig.isValidRepoSlug("evil.com/foo/bar"))
        assertFalse(AppUpdateConfig.isValidRepoSlug("only-owner"))
        assertFalse(AppUpdateConfig.isValidRepoSlug(""))
    }

    @Test
    fun allowedHttpsUrl_enforcesHttpsAndGithubHosts() {
        assertTrue(AppUpdateManager.isAllowedHttpsUrl("https://api.github.com/repos/a/b/releases/latest"))
        assertTrue(AppUpdateManager.isAllowedHttpsUrl("https://github.com/a/b/releases/download/v1.0.2/app.apk"))
        assertTrue(AppUpdateManager.isAllowedHttpsUrl("https://objects.githubusercontent.com/asset/123"))
        assertFalse(AppUpdateManager.isAllowedHttpsUrl("http://github.com/a/b/releases/download/v1/app.apk"))
        assertFalse(AppUpdateManager.isAllowedHttpsUrl("https://evil.example.com/app.apk"))
        assertFalse(AppUpdateManager.isAllowedHttpsUrl("file:///data/local/tmp/app.apk"))
    }

    @Test
    fun sanitizeFileName_blocksPathTraversal() {
        assertEquals("evil.apk", AppUpdateManager.sanitizeFileName("../../evil.apk"))
        assertEquals("autosaathi-update.apk", AppUpdateManager.sanitizeFileName("not-an-apk.txt"))
        assertEquals("autosaathi-v1.0.3.apk", AppUpdateManager.sanitizeFileName("autosaathi-v1.0.3.apk"))
    }

    @Test
    fun parseVersionCodeFallback_parsesRunNumberTag() {
        assertEquals(6, AppUpdateManager.parseVersionCodeFallback("v1.0.5", 1))
        assertEquals(12, AppUpdateManager.parseVersionCodeFallback("v12", 1))
        assertEquals(1, AppUpdateManager.parseVersionCodeFallback("release", 1))
    }
}
