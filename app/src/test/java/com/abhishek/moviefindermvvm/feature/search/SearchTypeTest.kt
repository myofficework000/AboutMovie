package com.abhishek.moviefindermvvm.feature.search

import com.abhishek.moviefindermvvm.core.common.Resource
import com.abhishek.moviefindermvvm.domain.model.Movie
import com.abhishek.moviefindermvvm.domain.model.MovieDetails
import com.abhishek.moviefindermvvm.domain.model.MoviePage
import com.abhishek.moviefindermvvm.domain.model.SearchType
import com.abhishek.moviefindermvvm.domain.repository.FavoritesRepository
import com.abhishek.moviefindermvvm.domain.repository.MovieRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.Assert.assertEquals
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SearchTypeTest {
    @Test
    fun `switching type starts a new search and pagination keeps its type`() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        try {
            val calls = mutableListOf<Triple<String, Int, SearchType>>()
            val movies = object : MovieRepository {
                override fun searchMovies(query: String, page: Int, type: SearchType): Flow<Resource<MoviePage>> {
                    calls += Triple(query, page, type)
                    val movie = Movie("$type-$page", "Title", "2026", "", type.apiValue)
                    return flowOf(Resource.Success(MoviePage(listOf(movie), 2)))
                }
                override fun movieDetails(imdbId: String): Flow<Resource<MovieDetails>> = flowOf()
            }
            val favorites = object : FavoritesRepository {
                override fun observeFavoriteIds() = flowOf(emptySet<String>())
                override suspend fun toggle(imdbId: String) = Unit
            }
            val viewModel = SearchViewModel(movies, favorites)
            runCurrent()
            viewModel.accept(SearchIntent.TypeChanged(SearchType.SERIES))
            runCurrent()
            assertEquals(listOf("SERIES-1"), viewModel.state.value.movies.map { it.id })
            viewModel.accept(SearchIntent.QueryChanged("a different draft"))
            viewModel.accept(SearchIntent.LoadNextPage)
            runCurrent()
            assertEquals(Triple("Batman", 2, SearchType.SERIES), calls.last())
            assertEquals(listOf("SERIES-1", "SERIES-2"), viewModel.state.value.movies.map { it.id })
        } finally {
            Dispatchers.resetMain()
        }
    }
}
