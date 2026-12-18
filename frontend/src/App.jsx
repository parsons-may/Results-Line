import { useEffect, useRef, useState } from 'react'
import * as api from './api'
import './App.css'

const GENERIC_ERROR = 'Something went wrong. Please try again.'
const OFFICE_LINE = '555-0100'
const OFFICE_LINE_NOTE = '(made-up number for the simulation)'

export default function App() {
  const [demoMode, setDemoMode] = useState(false)
  const [sessionId, setSessionId] = useState(null)
  // idle (no call) | verify (asking who is calling) | ask (verified) | ended (handed to staff)
  const [stage, setStage] = useState('idle')
  const [messages, setMessages] = useState([])
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')
  const [name, setName] = useState('')
  const [dob, setDob] = useState('')
  const [question, setQuestion] = useState('')
  const endRef = useRef(null)

  useEffect(() => {
    api
      .getInfo()
      .then((info) => setDemoMode(Boolean(info.demoMode)))
      .catch(() => {})
  }, [])

  useEffect(() => {
    endRef.current?.scrollIntoView?.({ behavior: 'smooth' })
  }, [messages, busy])

  const addMessage = (message) => setMessages((current) => [...current, message])

  async function startCall() {
    setBusy(true)
    setError('')
    try {
      const call = await api.startCall()
      setSessionId(call.sessionId)
      setMessages([{ role: 'assistant', text: call.greeting }])
      setName('')
      setDob('')
      setQuestion('')
      setStage('verify')
    } catch {
      setError(GENERIC_ERROR)
    } finally {
      setBusy(false)
    }
  }

  function endCall() {
    setSessionId(null)
    setMessages([])
    setName('')
    setDob('')
    setQuestion('')
    setError('')
    setStage('idle')
  }

  async function submitVerify(event) {
    event.preventDefault()
    setBusy(true)
    setError('')
    addMessage({ role: 'caller', text: `${name}, born ${dob}` })
    try {
      const result = await api.verify(sessionId, name, dob)
      addMessage({ role: 'assistant', text: result.message })
      if (result.outcome === 'VERIFIED') setStage('ask')
      if (result.outcome === 'LOCKED') setStage('ended')
    } catch {
      setError(GENERIC_ERROR)
    } finally {
      setBusy(false)
    }
  }

  async function submitQuestion(event) {
    event.preventDefault()
    const text = question.trim()
    if (!text) return
    setBusy(true)
    setError('')
    addMessage({ role: 'caller', text })
    setQuestion('')
    try {
      const reply = await api.ask(sessionId, text)
      addMessage({
        role: 'assistant',
        kind: reply.type,
        text: reply.text,
        fieldsUsed: reply.fieldsUsed,
        reason: reply.reason,
      })
    } catch {
      setError(GENERIC_ERROR)
    } finally {
      setBusy(false)
    }
  }

  const notices = (
    <>
      <p className="banner">
        Simulation only. All patient data is made up. This is not medical advice.
      </p>
      {demoMode && (
        <p className="banner demo">
          Demo mode: replies come from a simple keyword script, not Claude.
        </p>
      )}
    </>
  )

  return (
    <main className="app">
      <h1>
        <span className="logo" aria-hidden="true">
          <svg viewBox="0 0 24 24" width="20" height="20" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round">
            <path d="M22 16.92v3a2 2 0 0 1-2.18 2 19.79 19.79 0 0 1-8.63-3.07 19.5 19.5 0 0 1-6-6 19.79 19.79 0 0 1-3.07-8.67A2 2 0 0 1 4.11 2h3a2 2 0 0 1 2 1.72 12.84 12.84 0 0 0 .7 2.81 2 2 0 0 1-.45 2.11L8.09 9.91a16 16 0 0 0 6 6l1.27-1.27a2 2 0 0 1 2.11-.45 12.84 12.84 0 0 0 2.81.7A2 2 0 0 1 22 16.92z" />
          </svg>
        </span>
        Results Line
      </h1>
      {stage === 'idle' && <p className="subtitle">Ask about your procedure results</p>}
      {stage !== 'idle' && notices}

      {stage === 'idle' && (
        <section className="intro card" aria-label="About this simulation">
          <p className="lead">
            A simulated phone line where a patient asks about the results of their colonoscopy.
            It answers only from that patient's own record, and passes everything else to a staff member.
          </p>

          <h2>How it works</h2>
          <ol className="steps">
            <li>
              <strong>Confirm who you are.</strong> You give a name and date of birth. Nothing about a
              record is shared before this matches.
            </li>
            <li>
              <strong>Ask about your results.</strong> Type a question, such as how many polyps were found
              or when your next colonoscopy is due.
            </li>
            <li>
              <strong>Get an answer or a handoff.</strong> If the answer is in your record, you get it along
              with the record fields it came from. If not, you are passed to a staff member.
            </li>
          </ol>

          <div className="scope">
            <div className="can">
              <h2>It can tell you</h2>
              <ul>
                <li>What procedure you had, and when</li>
                <li>How many polyps were found, and how big the largest was</li>
                <li>What the lab result says</li>
                <li>Your follow-up interval</li>
              </ul>
            </div>
            <div className="cannot">
              <h2>It will not</h2>
              <ul>
                <li>Give medical advice</li>
                <li>Say you are fine or that you should not worry</li>
                <li>Share anyone else's information</li>
                <li>Book or change appointments</li>
              </ul>
            </div>
          </div>

          <div className="start">
            <button onClick={startCall} disabled={busy}>
              Start a call
            </button>
          </div>
        </section>
      )}

      {stage === 'idle' && <div className="notices-below">{notices}</div>}

      {stage !== 'idle' && (
        <>
          <ol className="transcript" aria-label="Call transcript">
            {messages.map((m, i) => {
              const isEmergency = m.kind === 'handoff' && m.reason === 'possible emergency' && /911/.test(m.text)
              return (
                <li
                  key={i}
                  className={`bubble ${m.role} ${m.kind === 'handoff' ? 'handoff' : ''} ${isEmergency ? 'emergency' : ''}`}
                  role={isEmergency ? 'alert' : undefined}
                >
                  <span className="who">{m.role === 'assistant' ? 'Results Line' : 'You'}</span>
                  <span className="text">{m.text}</span>
                  {m.kind === 'handoff' && !isEmergency && (
                    <span className="office-line">
                      You can call the office at <strong>{OFFICE_LINE}</strong> {OFFICE_LINE_NOTE}
                    </span>
                  )}
                  {m.fieldsUsed && m.fieldsUsed.length > 0 && (
                    <span className="meta">Record fields used: {m.fieldsUsed.join(', ')}</span>
                  )}
                  {m.reason && <span className="meta">Staff note (not spoken to the caller): {m.reason}</span>}
                </li>
              )
            })}
            {busy && (
              <li className="bubble assistant thinking" aria-live="polite">
                <span className="who">Results Line</span>
                <span className="text">Thinking…</span>
              </li>
            )}
            <li ref={endRef} aria-hidden="true" />
          </ol>

          {error && (
            <p className="error" role="alert">
              {error}
            </p>
          )}

          {stage === 'verify' && (
            <form onSubmit={submitVerify} className="entry">
              <p className="emergency-notice" role="note">
                If this is an emergency, hang up and call 911.
              </p>
              <label>
                Full name
                <input value={name} onChange={(e) => setName(e.target.value)} autoComplete="off" />
              </label>
              <label>
                Date of birth
                <input type="date" value={dob} onChange={(e) => setDob(e.target.value)} />
              </label>
              <button type="submit" disabled={busy || !name.trim() || !dob}>
                Verify
              </button>
            </form>
          )}

          {stage === 'ask' && (
            <form onSubmit={submitQuestion} className="entry">
              <label>
                Your question
                <input
                  value={question}
                  onChange={(e) => setQuestion(e.target.value)}
                  maxLength={500}
                  autoComplete="off"
                />
              </label>
              <button type="submit" disabled={busy || !question.trim()}>
                Ask
              </button>
            </form>
          )}

          {stage === 'ended' && (
            <p className="ended">
              This call has ended. You can call the office at <strong>{OFFICE_LINE}</strong> {OFFICE_LINE_NOTE}.
            </p>
          )}

          <div className="actions">
            <button className="secondary" onClick={endCall} disabled={busy}>
              End call
            </button>
            <button className="secondary" onClick={startCall} disabled={busy}>
              Start a new call
            </button>
          </div>
        </>
      )}
    </main>
  )
}
