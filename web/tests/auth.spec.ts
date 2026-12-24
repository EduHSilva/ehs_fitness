import { describe, expect, it } from 'vitest'
import { INVALID_CPF_MESSAGE, cpfDigits, formatCpf, isValidCpf } from '~/features/auth/cpf'
import { decodeGoogleIdTokenEmail } from '~/features/auth/google'
import { sessionUserFromAuth } from '~/composables/useSession'

function googleToken(payload: Record<string, unknown>) {
  const encode = (value: unknown) => Buffer.from(JSON.stringify(value)).toString('base64url')
  return `${encode({ alg: 'RS256' })}.${encode(payload)}.assinatura`
}

describe('CPF do cadastro', () => {
  it('mascara e normaliza para 11 dígitos', () => {
    expect(formatCpf('52998224725')).toBe('529.982.247-25')
    expect(formatCpf('529.982.247-25')).toBe('529.982.247-25')
    expect(formatCpf('5299')).toBe('529.9')
    expect(cpfDigits('529.982.247-25')).toBe('52998224725')
    expect(cpfDigits('123456789012345')).toBe('12345678901')
    expect(formatCpf('abc')).toBe('')
  })

  it('valida os dígitos verificadores', () => {
    expect(isValidCpf('529.982.247-25')).toBe(true)
    expect(isValidCpf('52998224725')).toBe(true)
    expect(isValidCpf('52998224724')).toBe(false)
    expect(isValidCpf('111.111.111-11')).toBe(false)
    expect(isValidCpf('123')).toBe(false)
    expect(INVALID_CPF_MESSAGE).toBe('CPF inválido: informe 11 dígitos válidos')
  })
})

describe('vínculo Google', () => {
  it('lê o e-mail do payload do ID token apenas para exibição', () => {
    expect(decodeGoogleIdTokenEmail(googleToken({ email: 'ana@example.com' }))).toBe('ana@example.com')
    expect(decodeGoogleIdTokenEmail('token-invalido')).toBe('')
    expect(decodeGoogleIdTokenEmail(googleToken({ sub: '123' }))).toBe('')
  })
})

describe('sessão com dados de conta', () => {
  it('mapeia cpf, googleLinked e googleEmail do login/me', () => {
    expect(sessionUserFromAuth({
      token: 'jwt',
      id: 'u1',
      username: 'Ana',
      email: 'ana@example.com',
      roles: ['HEALTH_USER'],
      apps: ['FITNESS'],
      cpf: '52998224725',
      googleLinked: true,
      googleEmail: 'ana@gmail.com'
    })).toEqual({
      id: 'u1',
      name: 'Ana',
      username: 'Ana',
      email: 'ana@example.com',
      roles: ['HEALTH_USER'],
      apps: ['FITNESS'],
      cpf: '52998224725',
      googleLinked: true,
      googleEmail: 'ana@gmail.com'
    })
  })

  it('mantém os campos anteriores quando a resposta não os traz', () => {
    const previous = {
      id: 'u1',
      name: 'Ana',
      username: 'Ana',
      email: 'ana@example.com',
      roles: ['HEALTH_USER'],
      googleLinked: true,
      googleEmail: 'ana@gmail.com',
      cpf: '52998224725'
    }
    expect(sessionUserFromAuth({ token: 'novo' }, previous)).toMatchObject(previous)
    expect(sessionUserFromAuth({
      username: 'Ana',
      email: 'ana@example.com',
      googleLinked: false,
      googleEmail: null
    }, previous)).toMatchObject({ googleLinked: false, googleEmail: null, cpf: '52998224725' })
  })
})
