import { useEffect, useState } from 'react'
import { prepareImage } from '@/lib/image'

type AttachedImage = { file: Blob; previewUrl: string }

/** The image someone has added to a tweet they are writing, if any. */
export function useAttachedImage() {
  const [image, setImage] = useState<AttachedImage | null>(null)
  const [error, setError] = useState<string | null>(null)

  useEffect(() => {
    if (image) return () => URL.revokeObjectURL(image.previewUrl)
  }, [image])

  async function attach(original: File) {
    setError(null)
    try {
      const file = await prepareImage(original)
      setImage({ file, previewUrl: URL.createObjectURL(file) })
    } catch {
      setError('That file can’t be opened as an image. Try another one.')
    }
  }

  return { image, error, attach, remove: () => setImage(null) }
}
