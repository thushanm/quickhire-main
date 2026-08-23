import { useEffect, useState } from 'react'
import { getAllJobs, createJob, updateJob, deleteJob } from '../api/jobApi'
import { getAllUsers } from '../api/userApi'

const emptyForm = { title: '', description: '', budget: '', postedBy: '', userId: '' }

export default function JobsPage() {
  const [jobs, setJobs] = useState([])
  const [users, setUsers] = useState([])
  const [form, setForm] = useState(emptyForm)
  const [editingId, setEditingId] = useState(null)
  const [msg, setMsg] = useState({ text: '', type: '' })

  const notify = (text, type = 'success') => {
    setMsg({ text, type })
    setTimeout(() => setMsg({ text: '', type: '' }), 3000)
  }

  const load = async () => {
    const [jobsResult, usersResult] = await Promise.allSettled([getAllJobs(), getAllUsers()])

    if (jobsResult.status === 'fulfilled') {
      setJobs(jobsResult.value.data)
    }

    if (usersResult.status === 'fulfilled') {
      setUsers(usersResult.value.data)
    }

    if (jobsResult.status === 'rejected' || usersResult.status === 'rejected') {
      const failedData = [
        jobsResult.status === 'rejected' ? 'jobs' : '',
        usersResult.status === 'rejected' ? 'users' : '',
      ].filter(Boolean).join(' and ')
      notify(`Failed to load ${failedData}`, 'error')
    }
  }

  // Initial API load completes asynchronously before updating state.
  // eslint-disable-next-line react-hooks/set-state-in-effect, react-hooks/exhaustive-deps
  useEffect(() => { load() }, [])

  const handleUserSelect = (e) => {
    const user = users.find(u => String(u.id) === e.target.value)
    setForm(current => ({
      ...current,
      userId: e.target.value,
      postedBy: user?.fullName || '',
    }))
  }

  const handleSubmit = async (e) => {
    e.preventDefault()

    const payload = {
      ...form,
      userId: Number(form.userId),
    }

    try {
      if (editingId !== null) {
        await updateJob(editingId, payload)
        notify('Job updated!')
      } else {
        await createJob(payload)
        notify('Job posted!')
      }

      setEditingId(null)
      setForm(emptyForm)
      await load()
    } catch (err) {
      notify(err.response?.data?.message || `Failed to ${editingId !== null ? 'update' : 'post'} job`, 'error')
    }
  }

  const handleEdit = (job) => {
    setEditingId(job.id)
    setForm({
      title: job.title || '',
      description: job.description || '',
      budget: job.budget || '',
      postedBy: job.postedBy || '',
      userId: job.userId == null ? '' : String(job.userId),
    })
    window.scrollTo({ top: 0, behavior: 'smooth' })
  }

  const handleCancelEdit = () => {
    setEditingId(null)
    setForm(emptyForm)
  }

  const handleDelete = async (id) => {
    if (!confirm('Delete this job?')) return
    try {
      await deleteJob(id)
      if (editingId === id) handleCancelEdit()
      notify('Job deleted!')
      await load()
    } catch {
      notify('Failed to delete job', 'error')
    }
  }

  return (
    <div style={s.page}>
      <h2>Jobs</h2>
      {msg.text && <div style={msg.type === 'error' ? s.error : s.success}>{msg.text}</div>}

      <div style={s.card}>
        <h3>{editingId !== null ? 'Edit Job' : 'Post a Job'}</h3>
        <p style={s.hint}>Select any registered user to associate with this job</p>
        <form onSubmit={handleSubmit} style={s.form}>
          <select style={s.input} onChange={handleUserSelect} value={form.userId} required>
            <option value="" disabled>Select User</option>
            {users.map(u => (
              <option key={u.id} value={u.id}>{u.fullName} - {u.email} ({u.role})</option>
            ))}
          </select>
          <input style={s.input} placeholder="Job Title" value={form.title}
            onChange={e => setForm({ ...form, title: e.target.value })} required />
          <input style={s.input} placeholder="Budget (e.g. $500)" value={form.budget}
            onChange={e => setForm({ ...form, budget: e.target.value })} required />
          <input style={s.input} placeholder="Description" value={form.description}
            onChange={e => setForm({ ...form, description: e.target.value })} required />
          <div style={s.formActions}>
            <button style={s.btn} type="submit">
              {editingId !== null ? 'Save Changes' : 'Post Job'}
            </button>
            {editingId !== null && (
              <button style={s.cancelBtn} type="button" onClick={handleCancelEdit}>Cancel</button>
            )}
          </div>
        </form>
      </div>

      <h3 style={{ margin: '28px 0 12px' }}>All Jobs ({jobs.length})</h3>
      <table style={s.table}>
        <thead>
          <tr><th>Title</th><th>Description</th><th>Budget</th><th>Posted By</th><th>Status</th><th>Action</th></tr>
        </thead>
        <tbody>
          {jobs.length === 0 && (
            <tr><td colSpan={6} style={s.empty}>No jobs yet</td></tr>
          )}
          {jobs.map(j => (
            <tr key={j.id}>
              <td>{j.title}</td>
              <td>{j.description}</td>
              <td>{j.budget}</td>
              <td>{j.postedBy}</td>
              <td><span style={s.badge}>{j.status}</span></td>
              <td>
                <div style={s.rowActions}>
                  <button style={s.editBtn} onClick={() => handleEdit(j)}>Edit</button>
                  <button style={s.deleteBtn} onClick={() => handleDelete(j.id)}>Delete</button>
                </div>
              </td>
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  )
}

const s = {
  page: {
    padding: '32px',
    minHeight: '100vh',
    background: 'linear-gradient(135deg, #080b18 0%, #11152b 45%, #1b1033 100%)',
    color: '#eef2ff',
    fontFamily: "'Inter', 'Segoe UI', Arial, sans-serif"
  },

  card: {
    background: 'linear-gradient(145deg, #20264a, #14182f)',
    padding: '28px',
    borderRadius: '16px',
    maxWidth: '600px',
    border: '1px solid rgba(139, 92, 246, 0.25)',
    boxShadow: '0 10px 35px rgba(0, 0, 0, 0.4)'
  },

  form: {
    display: 'flex',
    flexDirection: 'column',
    gap: '13px',
    marginTop: '16px'
  },

  input: {
    padding: '11px 14px',
    borderRadius: '10px',
    border: '1px solid rgba(56, 189, 248, 0.3)',
    background: 'rgba(15, 23, 42, 0.85)',
    color: '#eef2ff',
    fontSize: '14px',
    outline: 'none',
    transition: 'all 0.3s ease'
  },

  btn: {
    padding: '12px 22px',
    background: 'linear-gradient(135deg, #6366f1, #8b5cf6, #d946ef)',
    color: '#fff',
    border: 'none',
    borderRadius: '10px',
    cursor: 'pointer',
    fontWeight: 600,
    fontSize: '14px',
    transition: 'all 0.3s ease',
    boxShadow: '0 5px 20px rgba(139, 92, 246, 0.35)'
  },

  formActions: {
    display: 'flex',
    gap: '10px'
  },

  cancelBtn: {
    padding: '12px 22px',
    background: '#334155',
    color: '#fff',
    border: 'none',
    borderRadius: '10px',
    cursor: 'pointer',
    fontWeight: 600,
    fontSize: '14px'
  },

  rowActions: {
    display: 'flex',
    gap: '8px',
    flexWrap: 'wrap'
  },

  editBtn: {
    padding: '7px 14px',
    background: 'linear-gradient(135deg, #0ea5e9, #6366f1)',
    color: '#fff',
    border: 'none',
    borderRadius: '8px',
    cursor: 'pointer',
    fontSize: '12px',
    fontWeight: 600,
    boxShadow: '0 4px 12px rgba(14, 165, 233, 0.25)'
  },

  deleteBtn: {
    padding: '7px 14px',
    background: 'linear-gradient(135deg, #ef4444, #e11d48)',
    color: '#fff',
    border: 'none',
    borderRadius: '8px',
    cursor: 'pointer',
    fontSize: '12px',
    fontWeight: 600,
    transition: 'all 0.3s ease',
    boxShadow: '0 4px 12px rgba(239, 68, 68, 0.25)'
  },

  table: {
    width: '100%',
    color: 'black',
    borderCollapse: 'collapse',
    background: 'linear-gradient(145deg, #1b203c, #11152a)',
    borderRadius: '14px',
    overflow: 'hidden',
    border: '1px solid rgba(99, 102, 241, 0.25)',
    boxShadow: '0 10px 30px rgba(0, 0, 0, 0.3)'
  },

  empty: {
    textAlign: 'center',
    padding: '28px',
    color: '#94a3b8',
    fontSize: '14px',
    fontStyle: 'italic'
  },

  error: {
    background: 'linear-gradient(135deg, rgba(239, 68, 68, 0.16), rgba(244, 63, 94, 0.08))',
    border: '1px solid rgba(248, 113, 113, 0.3)',
    color: '#fda4af',
    padding: '13px 18px',
    borderRadius: '10px',
    marginBottom: '20px',
    fontSize: '14px',
    fontWeight: 500,
    boxShadow: '0 5px 18px rgba(239, 68, 68, 0.08)'
  },

  success: {
    background: 'linear-gradient(135deg, rgba(34, 197, 94, 0.16), rgba(16, 185, 129, 0.08))',
    border: '1px solid rgba(52, 211, 153, 0.3)',
    color: '#6ee7b7',
    padding: '13px 18px',
    borderRadius: '10px',
    marginBottom: '20px',
    fontSize: '14px',
    fontWeight: 500,
    boxShadow: '0 5px 18px rgba(34, 197, 94, 0.08)'
  },

  hint: {
    color: '#94a3b8',
    fontSize: '13px',
    margin: '5px 0 0',
    lineHeight: 1.5
  },

  badge: {
    background: 'linear-gradient(135deg, rgba(56, 189, 248, 0.15), rgba(139, 92, 246, 0.18))',
    color: '#67e8f9',
    padding: '5px 12px',
    borderRadius: '20px',
    fontSize: '12px',
    fontWeight: 600,
    border: '1px solid rgba(56, 189, 248, 0.25)',
    display: 'inline-block',
    boxShadow: '0 3px 10px rgba(56, 189, 248, 0.08)'
  }
}
