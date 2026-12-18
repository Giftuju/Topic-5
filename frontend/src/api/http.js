import axios from 'axios'

export const TOKEN_KEY = 'courseqa_token'

/**
 * Single Axios instance for every API call.
 * - request interceptor: attaches the JWT as "Authorization: Bearer <token>"
 * - response interceptor: unwraps response.data and normalises errors to the backend's
 *   ApiError shape ({ status, code, message, fieldErrors }) so views can show err.message.
 */
const http = axios.create({
  baseURL: '/api',
  timeout: 30000
})

http.interceptors.request.use((config) => {
  const token = localStorage.getItem(TOKEN_KEY)
  if (token) {
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
})

http.interceptors.response.use(
  (response) => response.data,
  (error) => {
    const status = error.response?.status
    const data = error.response?.data

    if (status === 401 && !String(error.config?.url || '').includes('/auth/login')) {
      // Token expired or invalid: clear it and send the user back to the login page once.
      localStorage.removeItem(TOKEN_KEY)
      if (window.location.pathname !== '/login') {
        window.location.assign('/login?expired=1')
      }
    }

    const normalized =
      data && typeof data === 'object' && !(data instanceof Blob)
        ? data
        : {
            status: status || 0,
            message: status
              ? `Request failed with status ${status}`
              : 'Cannot reach the server. Make sure the backend is running on port 8080.'
          }
    return Promise.reject(normalized)
  }
)

export default http
