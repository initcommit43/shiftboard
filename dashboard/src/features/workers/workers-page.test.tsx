import { screen, waitFor, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { beforeEach, describe, expect, it } from 'vitest'

import { WorkerStatus } from '@/api/generated'
import { installFakeApi, jakob, lena, mira, problem } from '@/test/fake-api'
import { renderApp } from '@/test/render'

describe('worker pool', () => {
  let api: ReturnType<typeof installFakeApi>

  beforeEach(() => {
    api = installFakeApi()
    api.pending = [mira]
    api.pool = [
      { ...lena, status: WorkerStatus.ACTIVE },
      { ...jakob, status: WorkerStatus.INACTIVE },
    ]
    api.signIn()
  })

  it('lists the active workers, without pending signups', async () => {
    const user = userEvent.setup()
    const { router } = renderApp('/signups')
    const navigation = await screen.findByRole('navigation', { name: 'Hauptnavigation' })
    await user.click(within(navigation).getByRole('link', { name: 'Mitarbeiter:innen' }))

    const row = within(await screen.findByRole('row', { name: /Lena Hofer/ }))
    expect(row.getByText('lena.hofer@example.com')).toBeInTheDocument()
    expect(row.getByText('Service')).toBeInTheDocument()
    expect(screen.getAllByRole('row')).toHaveLength(2)
    expect(screen.getByText('1 aktive Person')).toBeInTheDocument()
    expect(router.state.location.pathname).toBe('/workers')
  })

  it('deactivates a worker after a confirmation', async () => {
    const user = userEvent.setup()
    renderApp('/workers')

    await user.click(await screen.findByRole('button', { name: 'Lena Hofer deaktivieren' }))
    const dialog = within(await screen.findByRole('alertdialog'))
    expect(dialog.getByText(/verliert alle Plätze/)).toBeInTheDocument()
    await user.click(dialog.getByRole('button', { name: 'Deaktivieren' }))

    expect(await screen.findByText('Lena Hofer ist deaktiviert')).toBeInTheDocument()
    expect(await screen.findByText('Niemand ist aktiv')).toBeInTheDocument()
    expect(api.count(`POST /workers/${lena.id}/deactivate`)).toBe(1)
  })

  it('keeps the worker when the confirmation is cancelled', async () => {
    const user = userEvent.setup()
    renderApp('/workers')

    await user.click(await screen.findByRole('button', { name: 'Lena Hofer deaktivieren' }))
    await user.click(within(await screen.findByRole('alertdialog')).getByRole('button', { name: 'Abbrechen' }))

    expect(screen.queryByRole('alertdialog')).not.toBeInTheDocument()
    expect(api.count(`POST /workers/${lena.id}/deactivate`)).toBe(0)
  })

  it('takes an inactive worker back', async () => {
    const user = userEvent.setup()
    renderApp('/workers')
    await user.click(await screen.findByRole('link', { name: 'Inaktiv' }))

    await user.click(await screen.findByRole('button', { name: 'Jakob Steiner wieder aktivieren' }))

    expect(await screen.findByText('Jakob Steiner ist wieder aktiv')).toBeInTheDocument()
    expect(await screen.findByText('Niemand ist inaktiv')).toBeInTheDocument()
  })

  it('says when the change failed and loads the list again', async () => {
    const user = userEvent.setup()
    api.respondOnce(`POST /workers/${jakob.id}/reactivate`, problem(500, 'internal_error'))
    renderApp('/workers?status=inactive')

    await user.click(await screen.findByRole('button', { name: 'Jakob Steiner wieder aktivieren' }))

    expect(await screen.findByText(/Etwas ist schiefgelaufen/)).toBeInTheDocument()
    await waitFor(() => {
      expect(screen.getByRole('button', { name: 'Jakob Steiner wieder aktivieren' })).toBeEnabled()
    })
  })

  it('shows an error and recovers on retry', async () => {
    const user = userEvent.setup()
    renderApp('/workers')
    // Fails the list itself; the pending count in the navigation shares the route.
    await screen.findByRole('row', { name: /Lena Hofer/ })
    api.failWorkers = true
    await user.click(screen.getByRole('link', { name: 'Inaktiv' }))

    expect(await screen.findByText('Mitarbeiter:innen konnten nicht geladen werden')).toBeInTheDocument()
    api.failWorkers = false
    await user.click(screen.getByRole('button', { name: 'Erneut versuchen' }))

    expect(await screen.findByRole('row', { name: /Jakob Steiner/ })).toBeInTheDocument()
  })
})
