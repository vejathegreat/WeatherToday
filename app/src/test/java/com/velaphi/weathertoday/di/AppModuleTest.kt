package com.velaphi.weathertoday.di

import android.content.Context
import org.junit.Test
import org.koin.core.annotation.KoinExperimentalAPI
import org.koin.test.verify.verify

class AppModuleTest {
    @OptIn(KoinExperimentalAPI::class)
    @Test
    fun `every dependency has a definition`() = appModule.verify(
        // Context comes from Android; the others are values passed in the module itself.
        extraTypes = listOf(Context::class, String::class, Function0::class)
    )
}
