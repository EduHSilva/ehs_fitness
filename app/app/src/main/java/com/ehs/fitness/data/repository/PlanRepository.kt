package com.ehs.fitness.data.repository

import com.ehs.fitness.core.network.ApiException
import com.ehs.fitness.core.network.unwrap
import com.ehs.fitness.core.network.unwrapList
import com.ehs.fitness.data.mappers.Mappers
import com.ehs.fitness.data.model.PlanStatus
import com.ehs.fitness.data.model.TrainingPlan
import com.ehs.fitness.data.remote.PlanApi
import com.ehs.fitness.domain.plans.PlanDraft

/** Planos de periodização do próprio aluno (`GET/POST/PUT/DELETE /fitness/plans`). */
class PlanRepository(private val api: PlanApi) {
    suspend fun plans(): List<TrainingPlan> =
        api.list().unwrapList().mapNotNull(Mappers::plan)

    /** Plano em vigor do aluno; no máximo um por aluno segundo a API. */
    suspend fun activePlan(): TrainingPlan? =
        plans().firstOrNull { it.status == PlanStatus.ACTIVE }

    suspend fun plan(id: Int): TrainingPlan =
        Mappers.plan(api.get(id).unwrap())
            ?: throw ApiException("Plano não retornado pela API.")

    suspend fun create(draft: PlanDraft) {
        api.create(Mappers.planRequest(draft)).unwrap()
    }

    suspend fun update(id: Int, draft: PlanDraft) {
        api.update(id, Mappers.planRequest(draft)).unwrap()
    }

    suspend fun delete(id: Int) {
        api.delete(id)
    }

    suspend fun activate(id: Int) {
        api.activate(id)
    }
}
