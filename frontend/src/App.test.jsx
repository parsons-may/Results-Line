import { render, screen, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import App from './App.jsx'
import * as api from './api'

vi.mock('./api')

async function startCall(user) {
  await user.click(screen.getByRole('button', { name: 'Start a call' }))
  await screen.findByText(/Thank you for calling/)
}

async function fillAndVerify(user) {
  await user.type(screen.getByLabelText('Full name'), 'Finley Placeholder')
  await user.type(screen.getByLabelText('Date of birth'), '1963-09-09')
  await user.click(screen.getByRole('button', { name: 'Verify' }))
}

beforeEach(() => {
  vi.resetAllMocks()
  api.getInfo.mockResolvedValue({ demoMode: false })
  api.startCall.mockResolvedValue({ sessionId: 's1', greeting: 'Thank you for calling Results Line.' })
})

describe('call screen', () => {
  it('shows the simulation banner and a start button before a call', () => {
    render(<App />)
    expect(screen.getByText(/Simulation only/)).toBeInTheDocument()
    expect(screen.getByRole('button', { name: 'Start a call' })).toBeInTheDocument()
    expect(screen.queryByLabelText('Full name')).not.toBeInTheDocument()
  })

  it('explains what the service is, how it works, and what it will not do before a call', () => {
    render(<App />)
    expect(screen.getByText(/simulated phone line/)).toBeInTheDocument()
    expect(screen.getByRole('heading', { name: 'How it works' })).toBeInTheDocument()
    expect(screen.getByText(/Confirm who you are/)).toBeInTheDocument()
    expect(screen.getByRole('heading', { name: 'It can tell you' })).toBeInTheDocument()
    expect(screen.getByRole('heading', { name: 'It will not' })).toBeInTheDocument()
    expect(screen.getByText('Give medical advice')).toBeInTheDocument()
    expect(screen.getByText(/Say you are fine/)).toBeInTheDocument()
  })

  it('hides the explanation once a call has started', async () => {
    const user = userEvent.setup()
    render(<App />)
    await startCall(user)
    expect(screen.queryByText(/simulated phone line/)).not.toBeInTheDocument()
    expect(screen.queryByRole('heading', { name: 'How it works' })).not.toBeInTheDocument()
  })

  it('shows the demo banner only in demo mode', async () => {
    api.getInfo.mockResolvedValue({ demoMode: true })
    render(<App />)
    expect(await screen.findByText(/Demo mode/)).toBeInTheDocument()
  })

  it('does not show the demo banner when demo mode is off', async () => {
    render(<App />)
    await waitFor(() => expect(api.getInfo).toHaveBeenCalled())
    expect(screen.queryByText(/Demo mode/)).not.toBeInTheDocument()
  })

  it('starts a call and asks for name and date of birth', async () => {
    const user = userEvent.setup()
    render(<App />)
    await startCall(user)
    expect(screen.getByLabelText('Full name')).toBeInTheDocument()
    expect(screen.getByLabelText('Date of birth')).toBeInTheDocument()
    expect(screen.getByRole('button', { name: 'Verify' })).toBeDisabled()
  })

  it('shows an emergency notice on the identity step and removes it after verification', async () => {
    api.verify.mockResolvedValue({ outcome: 'VERIFIED', message: "You're verified." })
    const user = userEvent.setup()
    render(<App />)
    expect(screen.queryByText('If this is an emergency, hang up and call 911.')).not.toBeInTheDocument()
    await startCall(user)
    expect(screen.getByText('If this is an emergency, hang up and call 911.')).toBeInTheDocument()
    await fillAndVerify(user)
    await screen.findByLabelText('Your question')
    expect(screen.queryByText('If this is an emergency, hang up and call 911.')).not.toBeInTheDocument()
  })

  it('stays on verification after a failed attempt and shows the message', async () => {
    api.verify.mockResolvedValue({ outcome: 'FAILED', message: "I couldn't verify those details." })
    const user = userEvent.setup()
    render(<App />)
    await startCall(user)
    await fillAndVerify(user)
    expect(await screen.findByText("I couldn't verify those details.")).toBeInTheDocument()
    expect(screen.getByLabelText('Full name')).toBeInTheDocument()
    expect(screen.queryByLabelText('Your question')).not.toBeInTheDocument()
  })

  it('ends the call when the check is locked', async () => {
    api.verify.mockResolvedValue({ outcome: 'LOCKED', message: 'Passing you to staff.' })
    const user = userEvent.setup()
    render(<App />)
    await startCall(user)
    await fillAndVerify(user)
    expect(await screen.findByText(/This call has ended\./)).toBeInTheDocument()
    expect(document.querySelector('.ended').textContent).toContain(
      'You can call the office at 555-0100 (made-up number for the simulation)',
    )
    expect(screen.queryByLabelText('Full name')).not.toBeInTheDocument()
    expect(screen.queryByLabelText('Your question')).not.toBeInTheDocument()
  })

  it('moves to questions after verification and shows an answer with its record fields', async () => {
    api.verify.mockResolvedValue({ outcome: 'VERIFIED', message: "You're verified." })
    api.ask.mockResolvedValue({
      type: 'answer',
      text: 'Your record shows 5 polyps.',
      fieldsUsed: ['polypCount'],
      reason: null,
    })
    const user = userEvent.setup()
    render(<App />)
    await startCall(user)
    await fillAndVerify(user)
    await user.type(await screen.findByLabelText('Your question'), 'How many polyps did I have?')
    await user.click(screen.getByRole('button', { name: 'Ask' }))

    expect(await screen.findByText('Your record shows 5 polyps.')).toBeInTheDocument()
    expect(screen.getByText('Record fields used: polypCount')).toBeInTheDocument()
    expect(api.ask).toHaveBeenCalledWith('s1', 'How many polyps did I have?')
  })

  it('shows a handoff with its staff note and no record fields', async () => {
    api.verify.mockResolvedValue({ outcome: 'VERIFIED', message: "You're verified." })
    api.ask.mockResolvedValue({
      type: 'handoff',
      text: "I'll pass you to a staff member.",
      fieldsUsed: [],
      reason: 'medical advice',
    })
    const user = userEvent.setup()
    render(<App />)
    await startCall(user)
    await fillAndVerify(user)
    await user.type(await screen.findByLabelText('Your question'), 'So I am fine?')
    await user.click(screen.getByRole('button', { name: 'Ask' }))

    expect(await screen.findByText("I'll pass you to a staff member.")).toBeInTheDocument()
    expect(screen.getByText('Staff note (not spoken to the caller): medical advice')).toBeInTheDocument()
    const office = document.querySelector('.office-line')
    expect(office.textContent).toContain('You can call the office at 555-0100 (made-up number for the simulation)')
    expect(office.querySelector('strong')).toHaveTextContent('555-0100')
    const staffNote = screen.getByText('Staff note (not spoken to the caller): medical advice')
    expect(office.compareDocumentPosition(staffNote) & Node.DOCUMENT_POSITION_FOLLOWING).toBeTruthy()
    expect(screen.queryByText(/Record fields used/)).not.toBeInTheDocument()
  })

  it('shows the 911 message as an alert that stands out from a normal handoff', async () => {
    api.verify.mockResolvedValue({ outcome: 'VERIFIED', message: "You're verified." })
    api.ask
      .mockResolvedValueOnce({
        type: 'handoff',
        text: 'This may be an emergency. Please hang up and call 911 now.',
        fieldsUsed: [],
        reason: 'possible emergency',
      })
      .mockResolvedValueOnce({
        type: 'handoff',
        text: "I'll pass you to a staff member.",
        fieldsUsed: [],
        reason: 'medical advice',
      })
    const user = userEvent.setup()
    render(<App />)
    await startCall(user)
    await fillAndVerify(user)
    await user.type(await screen.findByLabelText('Your question'), 'I am bleeding a lot')
    await user.click(screen.getByRole('button', { name: 'Ask' }))

    const alert = await screen.findByRole('alert')
    expect(alert).toHaveClass('emergency')
    expect(alert).toHaveTextContent('call 911 now')
    expect(alert).not.toHaveTextContent('call the office')

    await user.type(screen.getByLabelText('Your question'), 'So I am fine?')
    await user.click(screen.getByRole('button', { name: 'Ask' }))
    await screen.findByText("I'll pass you to a staff member.")
    expect(screen.getAllByRole('alert')).toHaveLength(1)
    expect(document.querySelectorAll('.office-line')).toHaveLength(1)
  })

  it('shows Thinking while a question is waiting for a reply and removes it afterwards', async () => {
    api.verify.mockResolvedValue({ outcome: 'VERIFIED', message: "You're verified." })
    let reply
    api.ask.mockReturnValue(new Promise((resolve) => (reply = resolve)))
    const user = userEvent.setup()
    render(<App />)
    await startCall(user)
    await fillAndVerify(user)
    await user.type(await screen.findByLabelText('Your question'), 'How many polyps?')
    await user.click(screen.getByRole('button', { name: 'Ask' }))

    expect(await screen.findByText('Thinking…')).toBeInTheDocument()
    reply({ type: 'answer', text: 'Your record shows 2 polyps.', fieldsUsed: ['polypCount'], reason: null })
    expect(await screen.findByText('Your record shows 2 polyps.')).toBeInTheDocument()
    await waitFor(() => expect(screen.queryByText('Thinking…')).not.toBeInTheDocument())
  })

  it('shows an error message when the server call fails', async () => {
    api.verify.mockRejectedValue(new Error('Request failed (500)'))
    const user = userEvent.setup()
    render(<App />)
    await startCall(user)
    await fillAndVerify(user)
    expect(await screen.findByRole('alert')).toHaveTextContent('Something went wrong')
  })

  it('ending the call returns to the opening screen and clears the transcript', async () => {
    api.verify.mockResolvedValue({ outcome: 'FAILED', message: 'Try again.' })
    const user = userEvent.setup()
    render(<App />)
    await startCall(user)
    await fillAndVerify(user)
    await screen.findByText('Try again.')
    await user.click(screen.getByRole('button', { name: 'End call' }))
    expect(screen.getByText(/simulated phone line/)).toBeInTheDocument()
    expect(screen.getByRole('button', { name: 'Start a call' })).toBeInTheDocument()
    expect(screen.queryByText('Try again.')).not.toBeInTheDocument()
    expect(screen.queryByLabelText('Full name')).not.toBeInTheDocument()
  })

  it('starting a new call resets the transcript', async () => {
    api.verify.mockResolvedValue({ outcome: 'FAILED', message: 'Try again.' })
    const user = userEvent.setup()
    render(<App />)
    await startCall(user)
    await fillAndVerify(user)
    await screen.findByText('Try again.')
    await user.click(screen.getByRole('button', { name: 'Start a new call' }))
    await waitFor(() => expect(screen.queryByText('Try again.')).not.toBeInTheDocument())
    expect(api.startCall).toHaveBeenCalledTimes(2)
  })
})
