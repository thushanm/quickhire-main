import { useEffect, useState } from 'react'
import { uploadLogo } from '../api/fileApi'
import { getAllUsers, updateUser } from '../api/userApi'

export default function FilesPage() {
  const [users, setUsers] = useState([])
  const [logoFile, setLogoFile] = useState(null)
  const [companyId, setCompanyId] = useState('')
  const [msg, setMsg] = useState({ text: '', type: '' })

  const notify = (text, type = 'success') => {
    setMsg({ text, type })
    setTimeout(() => setMsg({ text: '', type: '' }), 3000)
  }

  const load = async () => {
    try {
      const res = await getAllUsers()
      setUsers(res.data)
    } catch {
      notify('Failed to load users', 'error')
    }
  }

  // Initial API load completes asynchronously before updating state.
  // eslint-disable-next-line react-hooks/set-state-in-effect, react-hooks/exhaustive-deps
  useEffect(() => { load() }, [])

  const handleLogoUpload = async (e) => {
    e.preventDefault()
    try {
      // 1. upload logo to file service
      const res = await uploadLogo(logoFile, companyId)
      const logoUrl = res.data.url

      // 2. save URL back to user service
      await updateUser(companyId, { logoUrl })

      notify('Logo uploaded and saved to company profile!')
      setLogoFile(null)
      setCompanyId('')
      load()
    } catch (err) {
      notify(err.response?.data?.message || 'Failed to upload logo', 'error')
    }
  }

  const clients = users.filter(u => u.role === 'CLIENT')
  const freelancers = users.filter(u => u.role === 'FREELANCER')

  return (
    <div style={s.page}>
      <h2>Files</h2>
      {msg.text && <div style={msg.type === 'error' ? s.error : s.success}>{msg.text}</div>}

      <div style={s.card}>
        <h3>Upload Company Logo</h3>
        <p style={s.hint}>Logo will be saved to the client's profile</p>
        <form onSubmit={handleLogoUpload} style={s.form}>
          <select style={s.input} value={companyId}
            onChange={e => setCompanyId(e.target.value)} required>
            <option value="" disabled>Select Client (Company)</option>
            {clients.map(u => (
              <option key={u.id} value={u.id}>{u.fullName} — {u.email}</option>
            ))}
          </select>
          <input type="file" accept="image/png,image/jpeg,image/webp"
            onChange={e => setLogoFile(e.target.files[0])} required />
          <button style={s.btn} type="submit">Upload Logo</button>
        </form>
      </div>

      {/* Clients with logos */}
      <h3 style={{ margin: '28px 0 12px' }}>Company Logos</h3>
      <div style={s.logoGrid}>
        {clients.length === 0 && <p style={s.empty}>No clients yet</p>}
        {clients.map(u => (
          <div key={u.id} style={s.logoCard}>
            {u.logoUrl
              ? <img src={u.logoUrl} alt={u.fullName} style={s.logo} />
              : <div style={s.logoPlaceholder}>No Logo</div>}
            <p style={s.logoName}>{u.fullName}</p>
            <p style={s.logoEmail}>{u.email}</p>
          </div>
        ))}
      </div>

      {/* Freelancers with resumes */}
      <h3 style={{ margin: '28px 0 12px' }}>Freelancer Resumes</h3>
      <table style={s.table}>
        <thead>
          <tr><th>Name</th><th>Email</th><th>Resume</th></tr>
        </thead>
        <tbody>
          {freelancers.length === 0 && (
            <tr><td colSpan={3} style={s.empty}>No freelancers yet</td></tr>
          )}
          {freelancers.map(u => (
            <tr key={u.id}>
              <td>{u.fullName}</td>
              <td>{u.email}</td>
              <td>
                {u.resumeUrl
                  ? <a href={u.resumeUrl} target="_blank" rel="noreferrer" style={s.link}>📄 View Resume</a>
                  : <span style={{ color: '#aaa', fontSize: '13px' }}>Not uploaded</span>}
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
    background: 'linear-gradient(135deg, #080b18 0%, #11152b 45%, #1b1033 100%)',
    minHeight: '100vh',
    color: '#eef2ff',
    fontFamily: "'Inter', 'Segoe UI', Arial, sans-serif"
  },

  card: {
    background: 'linear-gradient(145deg, rgba(31, 35, 65, 0.95), rgba(18, 22, 45, 0.98))',
    padding: '28px',
    borderRadius: '16px',
    maxWidth: '550px',
    marginBottom: '28px',
    border: '1px solid rgba(124, 92, 255, 0.3)',
    boxShadow: '0 10px 35px rgba(0, 0, 0, 0.45), 0 0 25px rgba(124, 92, 255, 0.08)'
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
    border: '1px solid rgba(99, 179, 237, 0.3)',
    background: 'rgba(15, 23, 42, 0.8)',
    color: '#eef2ff',
    fontSize: '14px',
    outline: 'none',
    transition: 'all 0.3s ease'
  },

  inputFocus: {
    borderColor: '#8b5cf6',
    boxShadow: '0 0 0 3px rgba(139, 92, 246, 0.18)',
    background: 'rgba(139, 92, 246, 0.08)'
  },

  select: {
    padding: '11px 14px',
    borderRadius: '10px',
    border: '1px solid rgba(56, 189, 248, 0.3)',
    background: '#151a32',
    color: '#eef2ff',
    fontSize: '14px',
    outline: 'none',
    transition: 'all 0.3s ease',
    cursor: 'pointer'
  },

  selectOption: {
    background: '#151a32',
    color: '#eef2ff'
  },

  btn: {
    padding: '12px 24px',
    background: 'linear-gradient(135deg, #6366f1 0%, #8b5cf6 45%, #d946ef 100%)',
    color: '#fff',
    border: 'none',
    borderRadius: '10px',
    cursor: 'pointer',
    fontWeight: 600,
    fontSize: '14px',
    transition: 'all 0.3s ease',
    boxShadow: '0 5px 20px rgba(139, 92, 246, 0.35)'
  },

  btnHover: {
    transform: 'translateY(-2px)',
    boxShadow: '0 8px 28px rgba(217, 70, 239, 0.4)'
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

  tableHeader: {
    background: 'linear-gradient(90deg, rgba(99, 102, 241, 0.22), rgba(217, 70, 239, 0.16))',
    padding: '15px 20px',
    textAlign: 'left',
    fontWeight: 600,
    color: '#c4b5fd',
    textTransform: 'uppercase',
    fontSize: '12px',
    letterSpacing: '0.7px',
    borderBottom: '1px solid rgba(139, 92, 246, 0.25)'
  },

  tableCell: {
    padding: '15px 20px',
    borderTop: '1px solid rgba(99, 102, 241, 0.1)',
    color: '#e2e8f0',
    fontSize: '14px'
  },

  tableRowHover: {
    background: 'linear-gradient(90deg, rgba(99, 102, 241, 0.08), rgba(217, 70, 239, 0.05))'
  },

  logoGrid: {
    display: 'flex',
    gap: '20px',
    flexWrap: 'wrap',
    marginBottom: '32px'
  },

  logoCard: {
    background: 'linear-gradient(145deg, #20264a, #14182f)',
    borderRadius: '16px',
    padding: '20px',
    textAlign: 'center',
    minWidth: '150px',
    flex: '1 0 auto',
    maxWidth: '200px',
    border: '1px solid rgba(56, 189, 248, 0.2)',
    transition: 'all 0.3s ease',
    boxShadow: '0 8px 25px rgba(0, 0, 0, 0.25)'
  },

  logoCardHover: {
    transform: 'translateY(-5px)',
    borderColor: 'rgba(217, 70, 239, 0.5)',
    boxShadow: '0 12px 30px rgba(139, 92, 246, 0.2)'
  },

  logo: {
    width: '80px',
    height: '80px',
    objectFit: 'contain',
    borderRadius: '12px',
    background: 'linear-gradient(135deg, rgba(56, 189, 248, 0.1), rgba(139, 92, 246, 0.12))',
    padding: '5px',
    border: '1px solid rgba(56, 189, 248, 0.2)'
  },

  logoPlaceholder: {
    width: '80px',
    height: '80px',
    background: 'linear-gradient(135deg, rgba(56, 189, 248, 0.1), rgba(217, 70, 239, 0.1))',
    borderRadius: '12px',
    display: 'flex',
    alignItems: 'center',
    justifyContent: 'center',
    fontSize: '12px',
    color: '#94a3b8',
    margin: '0 auto',
    border: '1px dashed rgba(139, 92, 246, 0.4)'
  },

  logoName: {
    fontWeight: 600,
    marginTop: '11px',
    marginBottom: '4px',
    fontSize: '14px',
    color: '#f1f5f9'
  },

  logoEmail: {
    fontSize: '12px',
    color: '#94a3b8',
    marginTop: '2px'
  },

  empty: {
    color: '#94a3b8',
    padding: '24px 0',
    textAlign: 'center',
    fontStyle: 'italic'
  },

  error: {
    background: 'linear-gradient(135deg, rgba(239, 68, 68, 0.15), rgba(244, 63, 94, 0.08))',
    border: '1px solid rgba(248, 113, 113, 0.3)',
    color: '#fda4af',
    padding: '13px 20px',
    borderRadius: '10px',
    marginBottom: '20px',
    fontSize: '14px',
    fontWeight: 500,
    boxShadow: '0 5px 20px rgba(239, 68, 68, 0.08)'
  },

  success: {
    background: 'linear-gradient(135deg, rgba(34, 197, 94, 0.15), rgba(16, 185, 129, 0.08))',
    border: '1px solid rgba(52, 211, 153, 0.3)',
    color: '#6ee7b7',
    padding: '13px 20px',
    borderRadius: '10px',
    marginBottom: '20px',
    fontSize: '14px',
    fontWeight: 500,
    boxShadow: '0 5px 20px rgba(34, 197, 94, 0.08)'
  },

  hint: {
    color: '#94a3b8',
    fontSize: '13px',
    margin: '4px 0 12px 0'
  },

  link: {
    color: '#67e8f9',
    fontSize: '13px',
    textDecoration: 'none',
    fontWeight: 600,
    transition: 'all 0.3s ease'
  },

  linkHover: {
    color: '#a5f3fc',
    textDecoration: 'underline'
  },

  heading: {
    fontSize: '28px',
    fontWeight: 700,
    background: 'linear-gradient(90deg, #38bdf8, #8b5cf6, #d946ef)',
    WebkitBackgroundClip: 'text',
    WebkitTextFillColor: 'transparent',
    marginBottom: '24px'
  },

  sectionTitle: {
    color: '#f1f5f9',
    fontSize: '20px',
    fontWeight: 600,
    margin: '32px 0 16px 0',
    paddingBottom: '10px',
    borderBottom: '2px solid transparent',
    borderImage: 'linear-gradient(90deg, #38bdf8, #8b5cf6, #d946ef) 1'
  },

  notUploaded: {
    color: '#64748b',
    fontSize: '13px'
  },

  scrollbar: {
    '&::-webkit-scrollbar': {
      width: '8px',
      height: '8px'
    },
    '&::-webkit-scrollbar-track': {
      background: '#080b18'
    },
    '&::-webkit-scrollbar-thumb': {
      background: 'linear-gradient(#6366f1, #d946ef)',
      borderRadius: '10px'
    },
    '&::-webkit-scrollbar-thumb:hover': {
      background: 'linear-gradient(#38bdf8, #8b5cf6)'
    }
  }
}
