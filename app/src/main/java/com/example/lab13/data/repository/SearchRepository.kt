package com.example.lab13.data.repository

import com.example.lab13.data.local.SearchDao
import com.example.lab13.data.local.SearchEntity
import com.example.lab13.data.local.toLocalEntity
import com.example.lab13.data.model.SearchItem
import com.example.lab13.data.remote.SearchApi
import com.example.lab13.data.util.ConnectionCallback
import com.example.lab13.data.util.ConnectionManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SearchRepository @Inject constructor(
    private val searchApi: SearchApi,
    private val searchDao: SearchDao
) {

    companion object {
        private const val DEBOUNCE_TIMEOUT = 300L // ms
        private const val MIN_QUERY_LENGTH = 2
    }

    /**
     * Live search implementation with debounce and data combination
     */
    fun liveSearch(queryFlow: Flow<String>): Flow<SearchResult> {
        return queryFlow
            .map { it.trim() }
            .filter { it.length >= MIN_QUERY_LENGTH }
            .debounce(DEBOUNCE_TIMEOUT)
            .distinctUntilChanged()
            .flatMapLatest { query ->
                combine(
                    getLocalResults(query),
                    getRemoteResults(query),
                    getSearchHistory(query)
                ) { localResults, remoteResults, history ->
                    SearchResult(
                        query = query,
                        localResults = localResults,
                        remoteResults = remoteResults,
                        searchHistory = history,
                        isLoading = false
                    )
                }
                .onStart {
                    emit(SearchResult(query = query, isLoading = true))
                }
                .catch { throwable ->
                    emit(
                        SearchResult(
                            query = query,
                            error = throwable.message ?: "Unknown error",
                            isLoading = false
                        )
                    )
                }
            }
    }

    private fun getLocalResults(query: String): Flow<List<SearchItem>> {
        return searchDao.searchLocal(query)
            .map { items ->
                items.map { it.toSearchItem() }
            }
            .flowOn(Dispatchers.IO)
    }

    private fun getRemoteResults(query: String): Flow<List<SearchItem>> {
        return flow {
            try {
                // Simulate network delay
                delay(1000)
                // In a real app, we would call the API:
                // val results = searchApi.search(query)
                
                // For demo purposes, generate fake results if API fails or is not mocked
                val results = try {
                    searchApi.search(query)
                } catch (e: Exception) {
                    // Fallback to fake data
                    List(5) { i ->
                        SearchItem(
                            id = query.hashCode() + i,
                            title = "Result $i for $query",
                            description = "Description for result $i",
                            imageUrl = null
                        )
                    }
                }

                searchDao.insertAll(results.map { it.toLocalEntity(query) })
                emit(results)
            } catch (e: Exception) {
                emit(emptyList())
            }
        }
        .flowOn(Dispatchers.IO)
    }

    private fun getSearchHistory(query: String): Flow<List<String>> {
        return searchDao.getSimilarQueries(query)
            .flowOn(Dispatchers.IO)
    }

    fun watchConnectionState(): Flow<ConnectionState> = callbackFlow {
        val callback = object : ConnectionCallback {
            override fun onConnected() {
                trySend(ConnectionState.CONNECTED)
            }

            override fun onDisconnected() {
                trySend(ConnectionState.DISCONNECTED)
            }

            override fun onError(error: String) {
                trySend(ConnectionState.ERROR(error))
                close(Exception(error))
            }
        }

        ConnectionManager.registerCallback(callback)

        awaitClose {
            ConnectionManager.unregisterCallback(callback)
        }
    }

    // Pagination support
    fun loadMoreResults(query: String, currentCount: Int): Flow<List<SearchItem>> {
        return flow {
            delay(1000)
            val moreResults = List(5) { i ->
                SearchItem(
                    id = query.hashCode() + currentCount + i,
                    title = "More Result $i for $query",
                    description = "Additional description $i",
                    imageUrl = null
                )
            }
            emit(moreResults)
        }.flowOn(Dispatchers.IO)
    }

    // Complex channelFlow example
    fun watchMultipleDataSources(): Flow<CombinedData> = channelFlow {
        val localData = async { listOf("Local 1", "Local 2") } // Mock
        val remoteData = async { listOf("Remote 1", "Remote 2") } // Mock
        val cachedData = async { listOf("Cache 1") } // Mock

        val local = localData.await()
        val remote = remoteData.await()
        val cached = cachedData.await()

        send(CombinedData(local, remote, cached))
        
        // Keep flow open
        awaitClose { }
    }

    data class SearchResult(
        val query: String = "",
        val localResults: List<SearchItem> = emptyList(),
        val remoteResults: List<SearchItem> = emptyList(),
        val searchHistory: List<String> = emptyList(),
        val isLoading: Boolean = false,
        val error: String? = null
    )

    sealed class ConnectionState {
        object CONNECTED : ConnectionState()
        object DISCONNECTED : ConnectionState()
        data class ERROR(val message: String) : ConnectionState()
    }

    data class CombinedData(
        val local: List<String>,
        val remote: List<String>,
        val cached: List<String>
    ) {
        fun filterByQuery(query: String): CombinedData {
            // Simple filter implementation
            return CombinedData(
                local.filter { it.contains(query, ignoreCase = true) },
                remote.filter { it.contains(query, ignoreCase = true) },
                cached.filter { it.contains(query, ignoreCase = true) }
            )
        }
    }
}
