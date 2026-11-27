export type ApiRequest = (path: string, options?: RequestInit) => Promise<Response>

export class ApiError extends Error {
  constructor(readonly status: number, message: string) {
    super(message)
  }
}

export const send: ApiRequest = async (path, options) => {
  const response = await fetch(path, options)
  if (!response.ok) {
    const problem = await response.json().catch(() => null)
    const detail = typeof problem?.detail === 'string' ? problem.detail : 'The API request failed. Please try again.'
    throw new ApiError(response.status, detail)
  }
  return response
}

export function authorizedRequest(accessToken: string, onUnauthorized: () => void): ApiRequest {
  return async (path, options) => {
    const headers = new Headers(options?.headers)
    headers.set('Authorization', 'Bearer ' + accessToken)
    try {
      return await send(path, { ...options, headers })
    } catch (error) {
      if (error instanceof ApiError && error.status === 401) onUnauthorized()
      throw error
    }
  }
}
