export type ApiFieldError = {
  name: string
  code: string
  message: string
}

export class ApiError extends Error {
  readonly status: number
  readonly code: string
  readonly fields: ApiFieldError[]
  readonly current: unknown

  constructor(
    message: string,
    status: number,
    options?: { code?: string; fields?: ApiFieldError[]; current?: unknown },
  ) {
    super(message)
    this.status = status
    this.code = options?.code ?? 'UNKNOWN'
    this.fields = options?.fields ?? []
    this.current = options?.current
  }
}

async function parseError(response: Response): Promise<ApiError> {
  try {
    const body = (await response.json()) as {
      message?: string
      code?: string
      fields?: ApiFieldError[]
      current?: unknown
    }
    return new ApiError(body.message ?? `Request failed: ${response.status}`, response.status, {
      code: body.code,
      fields: body.fields,
      current: body.current,
    })
  } catch {
    return new ApiError(`Request failed: ${response.status}`, response.status)
  }
}

export async function apiGet<T>(path: string, query?: Record<string, string | undefined>): Promise<T> {
  const url = new URL(path, window.location.origin)
  if (query) {
    for (const [key, value] of Object.entries(query)) {
      if (value !== undefined && value !== '') {
        url.searchParams.set(key, value)
      }
    }
  }
  const response = await fetch(url.pathname + url.search)
  if (!response.ok) {
    throw await parseError(response)
  }
  return response.json() as Promise<T>
}

export async function apiSend<T>(
  method: 'POST' | 'PUT',
  path: string,
  body: unknown,
): Promise<T> {
  const response = await fetch(path, {
    method,
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(body),
  })
  if (!response.ok) {
    throw await parseError(response)
  }
  return response.json() as Promise<T>
}
