import API from './config'

export const getAllJobs = () =>
    API.get('/api/jobs')

export const getJobsByUser = (userId) =>
    API.get(`/api/jobs/user/${userId}`)

export const createJob = (data) =>
    API.post('/api/jobs', data)

export const updateJob = (id, data) =>
    API.put(`/api/jobs/${id}`, data)

export const deleteJob = (id) =>
    API.delete(`/api/jobs/${id}`)
