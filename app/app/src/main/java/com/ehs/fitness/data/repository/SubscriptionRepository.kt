package com.ehs.fitness.data.repository

import com.ehs.fitness.data.mappers.Mappers
import com.ehs.fitness.data.model.SubscriptionOverview
import com.ehs.fitness.data.remote.SubscriptionApi

/** Assinatura do usuário e limites do app Fitness (`GET /payments/subscriptions/me`). */
class SubscriptionRepository(private val api: SubscriptionApi) {
    suspend fun me(): SubscriptionOverview = Mappers.subscriptionOverview(api.me())
}
