package com.jbkstr.einkaufsliste

import android.app.Application
import com.jbkstr.einkaufsliste.data.local.AppDatabase
import com.jbkstr.einkaufsliste.data.preferences.ThemePreferences
import com.jbkstr.einkaufsliste.data.repository.ShoppingRepository

class EinkaufslisteApp : Application() {

    val database: AppDatabase by lazy { AppDatabase.getInstance(this) }
    val repository: ShoppingRepository by lazy { ShoppingRepository(database.shoppingDao()) }
    val themePreferences: ThemePreferences by lazy { ThemePreferences(this) }
}
