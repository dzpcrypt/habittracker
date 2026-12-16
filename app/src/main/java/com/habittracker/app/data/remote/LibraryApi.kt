package com.habittracker.app.data.remote

import com.habittracker.app.data.model.LibraryItem
import retrofit2.Call
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET

interface LibraryApi {

    @GET("thahtai-vip/d54d0af2b6c7b26a6ec55c67cd286910/raw/library.json")
    fun getLibrary(): Call<List<LibraryItem>>

    companion object {
        private const val BASE_URL = "https://gist.githubusercontent.com/"
        fun create(): LibraryApi {
            val retrofit = Retrofit.Builder()
                .addConverterFactory(GsonConverterFactory.create())
                .baseUrl(BASE_URL)
                .build()
            return retrofit.create(LibraryApi::class.java)
        }
    }
    }