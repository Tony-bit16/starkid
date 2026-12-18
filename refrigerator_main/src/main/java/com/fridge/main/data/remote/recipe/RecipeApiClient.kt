package com.fridge.main.data.remote.recipe

import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.scalars.ScalarsConverterFactory
import java.util.concurrent.TimeUnit

/**
 * Retrofit 单例，指向 HowToCook 仓库的 jsDelivr CDN 镜像。
 *
 * 选 jsDelivr 而不是 raw.githubusercontent.com：后者在国内网络环境下
 * TLS 握手后读取超时不可用，而 jsDelivr 的 gcore 节点实测可达。
 *
 * 只在这里组装 OkHttp/Retrofit，Repository 通过构造参数接收 [RecipeApi]，
 * 便于后续替换实现或在测试中注入假接口。
 */
internal object RecipeApiClient {

    private const val BASE_URL = "https://gcore.jsdelivr.net/gh/Anduin2017/HowToCook@master/"

    private val okHttpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .callTimeout(45, TimeUnit.SECONDS)
        .retryOnConnectionFailure(true)
        .addInterceptor { chain ->
            val request = chain.request().newBuilder()
                .header("User-Agent", "FridgeApp/1.0 (Android)")
                .build()
            chain.proceed(request)
        }
        .build()

    val api: RecipeApi by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(ScalarsConverterFactory.create())
            .build()
            .create(RecipeApi::class.java)
    }
}
