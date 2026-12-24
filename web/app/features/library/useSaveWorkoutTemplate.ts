import { saveWorkoutTemplateFromWorkout } from './library.api'
import { libraryErrorMessage } from './library'
import type { Workout } from '~/features/workouts/types'

/** Fluxo "Salvar como modelo" de um treino existente do aluno (snapshot na biblioteca). */
export function useSaveWorkoutTemplate() {
  const { request } = useFitnessApi()
  const source = ref<Workout | null>(null)
  const name = ref('')
  const saving = ref(false)
  const error = ref('')
  const feedback = ref('')

  const open = computed({
    get: () => Boolean(source.value),
    set: (value: boolean) => {
      if (!value && !saving.value) cancel()
    }
  })

  function start(workout: Workout) {
    error.value = ''
    feedback.value = ''
    source.value = workout
    name.value = workout.name
  }

  function cancel() {
    if (saving.value) return
    source.value = null
    name.value = ''
    error.value = ''
  }

  async function confirm(studentId: string): Promise<boolean> {
    const workout = source.value
    if (!workout || saving.value) return false
    if (!studentId) {
      error.value = 'Selecione um aluno antes de salvar o treino como modelo.'
      return false
    }
    error.value = ''
    feedback.value = ''
    saving.value = true
    try {
      const override = name.value.trim()
      await saveWorkoutTemplateFromWorkout(request, {
        workoutId: workout.id,
        studentId,
        name: override && override !== workout.name ? override : undefined
      })
      source.value = null
      name.value = ''
      feedback.value = `Treino "${override || workout.name}" salvo na biblioteca como modelo.`
      return true
    } catch (cause) {
      error.value = libraryErrorMessage(cause, 'Não foi possível salvar o treino como modelo.', 'from-workout')
      return false
    } finally {
      saving.value = false
    }
  }

  return { source, name, saving, error, feedback, open, start, cancel, confirm }
}
