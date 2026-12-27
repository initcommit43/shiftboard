import { CircleAlert, LoaderCircle, Trash2 } from 'lucide-react'
import { useState } from 'react'
import { useTranslation } from 'react-i18next'
import { Link } from 'react-router'

import { ApiError, errorMessage } from '@/api/errors'
import type { Worker } from '@/api/generated'
import { Alert, AlertTitle } from '@/components/ui/alert'
import {
  AlertDialog,
  AlertDialogCancel,
  AlertDialogContent,
  AlertDialogDescription,
  AlertDialogFooter,
  AlertDialogHeader,
  AlertDialogTitle,
  AlertDialogTrigger,
} from '@/components/ui/alert-dialog'
import { Button } from '@/components/ui/button'
import { sinceLastMonth } from '@/features/hours/period'

import { fullName, useDeleteWorker } from './queries'

/** Deletes a worker's account on their request, after a confirmation that says it is final. */
export function DeleteWorker({ worker }: { worker: Worker }) {
  const { t } = useTranslation()
  const remove = useDeleteWorker()
  const [open, setOpen] = useState(false)
  const name = fullName(worker)
  const hoursOpen = remove.error instanceof ApiError && remove.error.code === 'hours_not_approved'

  return (
    <AlertDialog
      open={open}
      onOpenChange={(next) => {
        if (!remove.isPending) {
          setOpen(next)
          remove.reset()
        }
      }}
    >
      <AlertDialogTrigger asChild>
        <Button
          variant="ghost"
          size="icon-sm"
          className="text-danger-text"
          aria-label={t('workers.delete.actionNamed', { name })}
          title={t('workers.delete.action')}
        >
          <Trash2 aria-hidden />
        </Button>
      </AlertDialogTrigger>
      <AlertDialogContent>
        <AlertDialogHeader>
          <AlertDialogTitle>{t('workers.delete.title', { name })}</AlertDialogTitle>
          <AlertDialogDescription>{t('workers.delete.description')}</AlertDialogDescription>
        </AlertDialogHeader>
        {remove.isError && (
          <Alert variant="destructive">
            <CircleAlert aria-hidden />
            <AlertTitle>{errorMessage(t, remove.error)}</AlertTitle>
            {hoursOpen && (
              <Link
                to={{ pathname: '/hours', search: new URLSearchParams(sinceLastMonth(new Date())).toString() }}
                className="col-start-2 justify-self-start underline"
              >
                {t('workers.delete.toHours')}
              </Link>
            )}
          </Alert>
        )}
        <AlertDialogFooter>
          <AlertDialogCancel asChild>
            <Button variant="outline" disabled={remove.isPending}>
              {t('workers.delete.keep')}
            </Button>
          </AlertDialogCancel>
          <Button
            variant="destructive"
            disabled={remove.isPending}
            onClick={() => {
              remove.mutate(worker, {
                onSuccess: () => {
                  setOpen(false)
                },
              })
            }}
          >
            {remove.isPending && <LoaderCircle aria-hidden className="animate-spin" />}
            {t('workers.delete.confirm')}
          </Button>
        </AlertDialogFooter>
      </AlertDialogContent>
    </AlertDialog>
  )
}
