package com.ehs.fitness.data.repository

import com.ehs.fitness.core.network.unwrapList
import com.ehs.fitness.data.mappers.Mappers
import com.ehs.fitness.data.model.Professional
import com.ehs.fitness.data.remote.ProfessionalApi

/** Diretório de personal trainers e nutricionistas ativos. */
class ProfessionalRepository(private val api: ProfessionalApi) {
    suspend fun professionals(): List<Professional> =
        api.list().unwrapList().mapNotNull(Mappers::professional)
}
