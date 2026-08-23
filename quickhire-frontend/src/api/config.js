import axios from 'axios'

const runtimeApiUrl = window.__QUICKHIRE_CONFIG__?.API_BASE_URL
const apiBaseUrl = runtimeApiUrl || import.meta.env.VITE_API_BASE_URL || 'http://localhost:8080'

const API = axios.create({
  baseURL: apiBaseUrl.replace(/\/$/, ''),
  timeout: 30000,
})

export default API
