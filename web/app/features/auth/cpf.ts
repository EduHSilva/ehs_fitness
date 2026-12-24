export const INVALID_CPF_MESSAGE = 'CPF inválido: informe 11 dígitos válidos'

/** Mantém somente os dígitos do CPF, limitados a 11. */
export function cpfDigits(value: string): string {
  return String(value ?? '').replace(/\D/g, '').slice(0, 11)
}

/** Aplica a máscara pt-BR 000.000.000-00 progressivamente. */
export function formatCpf(value: string): string {
  const digits = cpfDigits(value)
  let formatted = digits.slice(0, 3)
  if (digits.length > 3) formatted += `.${digits.slice(3, 6)}`
  if (digits.length > 6) formatted += `.${digits.slice(6, 9)}`
  if (digits.length > 9) formatted += `-${digits.slice(9, 11)}`
  return formatted
}

/** Valida o CPF pelos dígitos verificadores (o backend continua sendo a fonte da verdade). */
export function isValidCpf(value: string): boolean {
  const digits = cpfDigits(value)
  if (digits.length !== 11 || /^(\d)\1{10}$/.test(digits)) return false
  for (const size of [9, 10]) {
    let sum = 0
    for (let index = 0; index < size; index++) {
      sum += Number(digits[index]) * (size + 1 - index)
    }
    const check = ((sum * 10) % 11) % 10
    if (check !== Number(digits[size])) return false
  }
  return true
}
