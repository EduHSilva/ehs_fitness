import type { ApiRequest, ApiResponse } from '~/types/api'
import { exercisesPayload } from '~/features/workouts/workout.api'
import { foodsPayload } from '~/features/diet/diet.api'
import type { Workout, WorkoutExercise } from '~/features/workouts/types'
import type { MealFood, Meal } from '~/features/diet/types'
import type { MealTemplate, WorkoutTemplate } from './types'

export function fetchWorkoutTemplates(request: ApiRequest) {
  return request<ApiResponse<WorkoutTemplate[]>>('/fitness/library/workouts')
}

export function createWorkoutTemplate(request: ApiRequest, input: { name: string, dayOfWeek: number, exercises: WorkoutExercise[] }) {
  return request<ApiResponse<WorkoutTemplate>>('/fitness/library/workouts', {
    method: 'POST',
    body: {
      name: input.name,
      day_of_week: input.dayOfWeek,
      exercises: exercisesPayload(input.exercises)
    }
  })
}

export function updateWorkoutTemplate(request: ApiRequest, id: number, input: { name: string, dayOfWeek: number, exercises: WorkoutExercise[] }) {
  return request<ApiResponse<WorkoutTemplate>>(`/fitness/library/workouts/${encodeURIComponent(id)}`, {
    method: 'PUT',
    body: {
      name: input.name,
      day_of_week: input.dayOfWeek,
      exercises: exercisesPayload(input.exercises)
    }
  })
}

export function deleteWorkoutTemplate(request: ApiRequest, id: number) {
  return request<ApiResponse<WorkoutTemplate>>(`/fitness/library/workouts/${encodeURIComponent(id)}`, {
    method: 'DELETE'
  })
}

export function applyWorkoutTemplate(request: ApiRequest, id: number, input: { studentId: string, name?: string, dayOfWeek?: number }) {
  return request<ApiResponse<Workout>>(`/fitness/library/workouts/${encodeURIComponent(id)}/apply`, {
    method: 'POST',
    body: {
      student_id: input.studentId,
      ...(input.name ? { name: input.name } : {}),
      ...(typeof input.dayOfWeek === 'number' ? { day_of_week: input.dayOfWeek } : {})
    }
  })
}

export function saveWorkoutTemplateFromWorkout(request: ApiRequest, input: { workoutId: number, studentId: string, name?: string }) {
  return request<ApiResponse<WorkoutTemplate>>('/fitness/library/workouts/from-workout', {
    method: 'POST',
    body: {
      workout_id: input.workoutId,
      student_id: input.studentId,
      ...(input.name ? { name: input.name } : {})
    }
  })
}

export function fetchMealTemplates(request: ApiRequest) {
  return request<ApiResponse<MealTemplate[]>>('/fitness/library/meals')
}

export function createMealTemplate(request: ApiRequest, input: { name: string, hour: string, foods: MealFood[] }) {
  return request<ApiResponse<MealTemplate>>('/fitness/library/meals', {
    method: 'POST',
    body: {
      name: input.name,
      hour: input.hour,
      foods: foodsPayload(input.foods)
    }
  })
}

export function updateMealTemplate(request: ApiRequest, id: number, input: { name: string, hour: string, foods: MealFood[] }) {
  return request<ApiResponse<MealTemplate>>(`/fitness/library/meals/${encodeURIComponent(id)}`, {
    method: 'PUT',
    body: {
      name: input.name,
      hour: input.hour,
      foods: foodsPayload(input.foods)
    }
  })
}

export function deleteMealTemplate(request: ApiRequest, id: number) {
  return request<ApiResponse<MealTemplate>>(`/fitness/library/meals/${encodeURIComponent(id)}`, {
    method: 'DELETE'
  })
}

export function applyMealTemplate(request: ApiRequest, id: number, input: { studentId: string }) {
  return request<ApiResponse<Meal>>(`/fitness/library/meals/${encodeURIComponent(id)}/apply`, {
    method: 'POST',
    body: { student_id: input.studentId }
  })
}
