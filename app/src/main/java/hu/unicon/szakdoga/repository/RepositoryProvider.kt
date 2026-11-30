package hu.unicon.szakdoga.repository

import android.content.Context

object RepositoryProvider {
    private var repositoryInstance: AppRepository? = null
    private var activeMode: DataSourceMode? = null

    fun getRepository(context: Context): AppRepository {
        val currentMode = DataSourcePreferences.getMode(context)
        val appContext = context.applicationContext
        return getRepository(currentMode) { mode ->
            when (mode) {
                DataSourceMode.ORACLE_REST -> RemoteOracleRepository(appContext)
                DataSourceMode.LOCAL_SQLITE -> LocalSqliteRepository(appContext)
            }
        }
    }

    internal fun getRepository(
        currentMode: DataSourceMode,
        factory: (DataSourceMode) -> AppRepository,
    ): AppRepository {
        if (repositoryInstance == null || activeMode != currentMode) {
            activeMode = currentMode
            repositoryInstance = factory(currentMode)
        }
        return repositoryInstance!!
    }

    fun reset() {
        repositoryInstance = null
        activeMode = null
    }
}
