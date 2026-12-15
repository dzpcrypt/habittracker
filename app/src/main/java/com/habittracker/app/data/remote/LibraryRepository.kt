package com.habittracker.app.data.remote

import com.habittracker.app.data.model.LibraryItem
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

class LibraryRepository {

    // onResult(dữ liệu, lỗi): thành công thì lỗi = null, thất bại thì dữ liệu = null
    fun load(onResult: (List<LibraryItem>?, String?) -> Unit) {
        LibraryApi.create().getLibrary().enqueue(object : Callback<List<LibraryItem>> {

            override fun onResponse(
                call: Call<List<LibraryItem>>,
                response: Response<List<LibraryItem>>
            ) {
                val body = response.body()
                if (response.isSuccessful && body != null) {
                    onResult(body, null)
                } else {
                    onResult(null, "Máy chủ báo lỗi ${response.code()}")
                }
            }

            override fun onFailure(call: Call<List<LibraryItem>>, t: Throwable) {
                val msg = when (t) {
                    is java.net.UnknownHostException -> "Không có kết nối mạng"
                    is java.net.SocketTimeoutException -> "Mạng chậm quá, thử lại nhé"
                    is com.google.gson.JsonSyntaxException -> "Dữ liệu thư viện bị lỗi định dạng"
                    else -> "Không tải được thư viện"
                }
                onResult(null, msg)
            }
        })
    }
    }