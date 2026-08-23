// import API from './config'
//
// export const getAllJobs = () => API.get('/api/jobs')
// export const getJobsByUser = (postedBy) => API.get(`/api/jobs/user/${postedBy}`)
// export const createJob = (data) => API.post('/api/jobs', data)
// export const deleteJob = (id) => API.delete(`/api/jobs/${id}`)

import axios from 'axios'

const JOB_API_URL = 'http://localhost:8082'

export const getAllJobs = () =>
    axios.get(`${JOB_API_URL}/api/jobs`)

export const getJobsByUser = (postedBy) =>
    axios.get(`${JOB_API_URL}/api/jobs/user/${postedBy}`)

export const createJob = (data) =>
    axios.post(`${JOB_API_URL}/api/jobs`, data)

export const deleteJob = (id) =>
    axios.delete(`${JOB_API_URL}/api/jobs/${id}`)