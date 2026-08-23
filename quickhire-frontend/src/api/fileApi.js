// import API from './config'
//
// export const uploadResume = (file, userId) => {
//   const form = new FormData()
//   form.append('file', file)
//   form.append('userId', userId)
//   return API.post('/api/files/resume/upload', form, {
//     headers: { 'Content-Type': 'multipart/form-data' }
//   })
// }
//
// export const uploadLogo = (file, companyId) => {
//   const form = new FormData()
//   form.append('file', file)
//   form.append('companyId', companyId)
//   return API.post('/api/files/logo/upload', form, {
//     headers: { 'Content-Type': 'multipart/form-data' }
//   })
// }
//
// export const deleteFile = (url) => API.delete(`/api/files/delete?url=${encodeURIComponent(url)}`)

import axios from 'axios'

const FILE_API_URL = 'http://localhost:8089'

export const uploadResume = (file, userId) => {
  const form = new FormData()

  form.append('file', file)
  form.append('userId', userId)

  return axios.post(
      `${FILE_API_URL}/api/files/resume/upload`,
      form,
      {
        headers: {
          'Content-Type': 'multipart/form-data',
        },
      }
  )
}

export const uploadLogo = (file, companyId) => {
  const form = new FormData()

  form.append('file', file)
  form.append('companyId', companyId)

  return axios.post(
      `${FILE_API_URL}/api/files/logo/upload`,
      form,
      {
        headers: {
          'Content-Type': 'multipart/form-data',
        },
      }
  )
}

export const deleteFile = (url) =>
    axios.delete(
        `${FILE_API_URL}/api/files/delete?url=${encodeURIComponent(url)}`
    )