package com.fitx.program

import android.app.Application
import com.fitx.program.data.local.FitXDatabase
import com.fitx.program.data.local.InMemoryFitXRepository
import com.fitx.program.domain.repository.FitXRepository

class FitXApplication : Application() {
    internal val repository: FitXRepository by lazy {
        InMemoryFitXRepository(FitXDatabase(this))
    }
}
