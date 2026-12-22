import { File as NodeFile } from 'node:buffer'
import '@testing-library/jest-dom/vitest'
import { cleanup } from '@testing-library/react'
import { afterAll, afterEach, beforeAll, vi } from 'vitest'
import { FakeEventSource } from '@/test/live'
import { server } from '@/test/server'

// jsdom has no layout, so nothing ever scrolls into view. Tests press "Load more" instead.
vi.stubGlobal(
  'IntersectionObserver',
  class {
    observe() {}
    disconnect() {}
  },
)

vi.stubGlobal('scrollTo', () => {})
vi.stubGlobal('EventSource', FakeEventSource)

// jsdom does not implement modal dialogs either.
HTMLDialogElement.prototype.showModal = function () {
  this.open = true
}
HTMLDialogElement.prototype.close = function () {
  this.open = false
  this.dispatchEvent(new Event('close'))
}

// Node sends the forms, and wraps every file in the global File. It cannot read jsdom's.
vi.stubGlobal('File', NodeFile)

// jsdom cannot draw. This stands in for the browser's image tools: a file called "broken" is not an
// image, and every other file becomes a small JPEG.
vi.stubGlobal('createImageBitmap', async (file: File) => {
  if (file.name.startsWith('broken')) throw new DOMException('Not an image', 'InvalidStateError')
  return { width: 3200, height: 1600, close() {} }
})
HTMLCanvasElement.prototype.getContext = (() => ({ fillRect() {}, drawImage() {} })) as never
HTMLCanvasElement.prototype.toBlob = function (done, type) {
  done(new Blob([`${this.width}x${this.height}`], { type }))
}
URL.createObjectURL = () => 'blob:preview'
URL.revokeObjectURL = () => {}

beforeAll(() => server.listen({ onUnhandledFrame: 'error' }))
afterEach(() => {
  cleanup()
  server.resetHandlers()
  document.cookie = 'XSRF-TOKEN=; max-age=0'
})
afterAll(() => server.close())
