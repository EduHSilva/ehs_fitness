package com.ehs.fitness.data.repository

import com.ehs.fitness.core.network.ApiException
import com.ehs.fitness.core.network.unwrap
import com.ehs.fitness.data.mappers.Mappers
import com.ehs.fitness.data.model.StravaConnect
import com.ehs.fitness.data.model.StravaStatus
import com.ehs.fitness.data.model.StravaSyncResult
import com.ehs.fitness.data.remote.StravaApi

class StravaRepository(private val api: StravaApi) {
    suspend fun status(): StravaStatus =
        Mappers.stravaStatus(api.status().unwrap())

    suspend fun connect(): StravaConnect {
        val connect = Mappers.stravaConnect(api.connect().unwrap())
        if (connect.authorizeUrl.isBlank()) {
            throw ApiException("URL de autorização do Strava não retornada pela API.")
        }
        return connect
    }

    suspend fun sync(): StravaSyncResult =
        Mappers.stravaSync(api.sync().unwrap())

    suspend fun disconnect() {
        val result = api.disconnect().unwrap()
        if (!result.disconnected) {
            throw ApiException("A API não confirmou a desconexão do Strava.")
        }
    }
}
