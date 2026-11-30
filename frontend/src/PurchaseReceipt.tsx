import { useRef, useState } from 'react'
import type { ApiRequest } from './api'
import { downloadReceipt, uploadReceipt } from './purchases'
import type { ReceiptMetadata } from './purchases'

type Props = {
  request: ApiRequest
  purchaseId: number
  initialReceipt?: ReceiptMetadata
  disabled: boolean
}

export function PurchaseReceipt({ request, purchaseId, initialReceipt, disabled }: Props) {
  const [receipt, setReceipt] = useState(initialReceipt)
  const [file, setFile] = useState<File>()
  const [working, setWorking] = useState<'upload' | 'download'>()
  const [notice, setNotice] = useState('')
  const [error, setError] = useState('')
  const input = useRef<HTMLInputElement>(null)

  async function upload() {
    if (!file || working) return
    if (file.size > 10 * 1024 * 1024) {
      setError('The receipt must be at most 10 MiB.')
      return
    }

    setWorking('upload')
    setNotice('')
    setError('')
    try {
      setReceipt(await uploadReceipt(request, purchaseId, file))
      setFile(undefined)
      if (input.current) input.current.value = ''
      setNotice(receipt ? 'Receipt replaced.' : 'Receipt uploaded.')
    } catch (failure) {
      setError(failure instanceof Error ? failure.message : 'Couldn’t upload this receipt.')
    } finally {
      setWorking(undefined)
    }
  }

  async function download() {
    if (!receipt || working) return
    setWorking('download')
    setNotice('')
    setError('')
    try {
      const url = URL.createObjectURL(await downloadReceipt(request, purchaseId))
      const link = document.createElement('a')
      link.href = url
      link.download = receipt.fileName
      document.body.append(link)
      link.click()
      link.remove()
      window.setTimeout(() => URL.revokeObjectURL(url), 1_000)
    } catch (failure) {
      setError(failure instanceof Error ? failure.message : 'Couldn’t download this receipt.')
    } finally {
      setWorking(undefined)
    }
  }

  return (
    <section className="receipt-section" aria-labelledby="receipt-heading">
      <h3 id="receipt-heading">Receipt</h3>
      <fieldset disabled={disabled || Boolean(working)}>
        {receipt && (
          <div className="receipt-current">
            <span>{receipt.fileName}</span>
            <button className="button secondary" type="button" onClick={() => void download()}>
              {working === 'download' ? 'Downloading…' : 'Download receipt'}
            </button>
          </div>
        )}
        <label>{receipt ? 'Choose a replacement file' : 'Choose a receipt file'}
          <input ref={input} type="file" accept="application/pdf,image/jpeg,image/png"
            aria-describedby="receipt-hint" onChange={event => {
              setFile(event.target.files?.[0])
              setNotice('')
              setError('')
            }} />
        </label>
        <p id="receipt-hint" className="hint">PDF, JPEG or PNG, up to 10 MiB.</p>
        <button className="button secondary receipt-upload" type="button" disabled={!file}
          onClick={() => void upload()}>
          {working === 'upload' ? 'Uploading…' : receipt ? 'Replace receipt' : 'Upload receipt'}
        </button>
      </fieldset>
      {notice && <p className="hint" role="status">{notice}</p>}
      {error && <p className="error" role="alert">{error}</p>}
    </section>
  )
}
