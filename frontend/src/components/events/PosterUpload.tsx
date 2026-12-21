import { useRef, useState } from 'react'
import { ImagePlus, X } from 'lucide-react'
import { Button } from '@/components/ui/button'
import { useUploadPoster } from '@/hooks/useEvents'

const ACCEPTED_TYPES = ['image/jpeg', 'image/png', 'image/webp']
const MAX_BYTES = 5 * 1024 * 1024

interface PosterUploadProps {
  value: string
  onChange: (url: string) => void
}

export function PosterUpload({ value, onChange }: PosterUploadProps) {
  const input = useRef<HTMLInputElement>(null)
  const [error, setError] = useState<string | null>(null)
  const upload = useUploadPoster()

  const handleFile = (file: File | undefined) => {
    if (!file) return
    if (!ACCEPTED_TYPES.includes(file.type)) {
      setError('Choose a JPEG, PNG or WebP image.')
      return
    }
    if (file.size > MAX_BYTES) {
      setError('The image must be 5 MB or smaller.')
      return
    }
    setError(null)
    upload.mutate(file, {
      onSuccess: (response) => onChange(response.url),
      onError: (uploadError) => setError(uploadError.message),
    })
  }

  return (
    <div className="space-y-3">
      <input
        ref={input}
        id="poster"
        type="file"
        accept={ACCEPTED_TYPES.join(',')}
        className="sr-only"
        onChange={(event) => {
          handleFile(event.target.files?.[0])
          event.target.value = ''
        }}
      />
      {value ? (
        <div className="relative overflow-hidden rounded-2xl border">
          <img src={value} alt="Poster preview" className="aspect-[16/9] w-full object-cover" />
          <Button
            type="button"
            size="icon-sm"
            variant="secondary"
            className="absolute right-3 top-3"
            aria-label="Remove poster"
            onClick={() => onChange('')}
          >
            <X />
          </Button>
        </div>
      ) : (
        <button
          type="button"
          onClick={() => input.current?.click()}
          disabled={upload.isPending}
          className="flex aspect-[16/9] w-full flex-col items-center justify-center gap-2 rounded-2xl border border-dashed text-sm text-muted-foreground transition-colors hover:bg-muted disabled:opacity-60"
        >
          <ImagePlus className="size-6" />
          {upload.isPending ? 'Uploading…' : 'Upload a poster (JPEG, PNG or WebP, up to 5 MB)'}
        </button>
      )}
      {value && (
        <Button type="button" variant="outline" size="sm" disabled={upload.isPending} onClick={() => input.current?.click()}>
          {upload.isPending ? 'Uploading…' : 'Replace poster'}
        </Button>
      )}
      {error && (
        <p role="alert" className="text-xs text-destructive">
          {error}
        </p>
      )}
    </div>
  )
}
