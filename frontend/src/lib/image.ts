/** Plenty for any screen this app is used on. */
const maxSide = 1600

/**
 * Gets a photo ready to upload: the right way up, no larger than needed, and as JPEG. Phones produce
 * large files, and sometimes formats that other browsers cannot show.
 */
export async function prepareImage(file: Blob): Promise<Blob> {
  const image = await createImageBitmap(file)
  const scale = Math.min(1, maxSide / Math.max(image.width, image.height))
  const canvas = document.createElement('canvas')
  canvas.width = Math.max(1, Math.round(image.width * scale))
  canvas.height = Math.max(1, Math.round(image.height * scale))

  const context = canvas.getContext('2d')!
  context.fillStyle = 'white' // JPEG has no transparency
  context.fillRect(0, 0, canvas.width, canvas.height)
  context.drawImage(image, 0, 0, canvas.width, canvas.height)
  image.close()

  return new Promise((resolve, reject) =>
    canvas.toBlob(
      (blob) => (blob ? resolve(blob) : reject(new Error('The image could not be saved'))),
      'image/jpeg',
      0.85,
    ),
  )
}
