package com.example.data.remote

import com.squareup.moshi.JsonClass
import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Query
import retrofit2.http.Url

@JsonClass(generateAdapter = true)
data class UserTopUpRequest(
    val action: String = "ajukanTopUpParkir",
    val kategori: String,
    val nominalTopup: Int,
    val nama: String,
    val plat: String,
    val email: String,
    val alamat: String,
    val metodePembayaran: String = "TRANSFER",
    val bankTujuan: String = "",
    val buktiBase64: String = "",
    val catatanUser: String = "",
)

@JsonClass(generateAdapter = true)
data class TopUpRequestDto(
    val requestId: String = "",
    val waktu: String = "",
    val nama: String = "-",
    val plat: String = "-",
    val email: String = "-",
    val alamat: String = "-",
    val kategori: String = "Motor",
    val nominalTopup: Int = 0,
    val metodePembayaran: String = "TRANSFER",
    val bankTujuan: String = "",
    val buktiUrl: String = "",
    val catatanUser: String = "",
    val status: String = "MENUNGGU_VERIFIKASI",
    val catatanAdmin: String = "",
)

@JsonClass(generateAdapter = true)
data class UserTopUpResponse(
    val status: String = "error",
    val message: String? = null,
    val data: TopUpRequestDto? = null,
)

@JsonClass(generateAdapter = true)
data class AppsScriptKpiDto(
    val permohonanTopUp: List<TopUpRequestDto>? = null,
)

@JsonClass(generateAdapter = true)
data class AppsScriptDashboardResponse(
    val status: String = "error",
    val unlocked: Boolean = false,
    val message: String? = null,
    val transaksi: List<AppsScriptTrxDto>? = null,
    val arsip: List<AppsScriptArsipDto>? = null,
    val permohonanTopUp: List<TopUpRequestDto>? = null,
    val kpi: AppsScriptKpiDto? = null,
) {
    val effectiveTopUps: List<TopUpRequestDto>
        get() = permohonanTopUp.orEmpty().ifEmpty { kpi?.permohonanTopUp.orEmpty() }
}

@JsonClass(generateAdapter = true)
data class AppsScriptTrxDto(
    val section: String = "Section_1",
    val id: String = "",
    val waktu: String = "",
    val nama: String = "-",
    val plat: String = "-",
    val email: String = "-",
    val alamat: String = "-",
    val kategori: String = "Motor",
    val topupBaru: Int = 0,
    val rolloverLama: Int = 0,
    val totalSaldoAktif: Int = 0,
    val estimasiTap: Int = 0,
    val sisaReceh: Int = 0,
    val sisaHariAktif: Int = 30,
    val qrPayload: String = "",
    val status: String = "AKTIF",
)

@JsonClass(generateAdapter = true)
data class AppsScriptArsipDto(
    val id: String = "",
    val nama: String = "-",
    val plat: String = "-",
    val email: String = "-",
    val kategori: String = "Motor",
    val saldoMengendap: Int = 0,
    val tglArsip: String = "-",
    val sectionAsal: String = "Section_1",
)

interface SmartParkApiService {
    @GET
    suspend fun fetchUserDashboardRaw(
        @Url url: String,
        @Query("action") action: String = "getDashboardData",
        @Query("id") transactionId: String? = null,
        @Query("plat") platNomor: String? = null,
        @Query("pin") adminPin: String = "",
    ): Response<ResponseBody>

    @POST
    suspend fun submitUserTopUpRaw(
        @Url url: String,
        @Body body: UserTopUpRequest,
    ): Response<ResponseBody>
}
