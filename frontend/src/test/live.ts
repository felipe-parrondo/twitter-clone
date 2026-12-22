import { act } from '@testing-library/react'

/** jsdom has no EventSource. This one does nothing until a test plays the part of the API. */
export class FakeEventSource extends EventTarget {
  static readonly CLOSED = 2
  static connections = new Set<FakeEventSource>()
  readyState = 1

  constructor() {
    super()
    FakeEventSource.connections.add(this)
  }

  close() {
    FakeEventSource.connections.delete(this)
  }
}

export const connectionCount = () => FakeEventSource.connections.size

export function sendEvent(name: string, data: string | number = '') {
  dispatch(() => new MessageEvent(name, { data: String(data) }))
}

/** Loses the connection for a moment. Browsers restore it by themselves. */
export function interruptConnection() {
  dispatch(() => new Event('error'))
  dispatch(() => new Event('open'))
}

/** Answers with an error status, after which browsers do not try again. */
export function refuseConnection() {
  FakeEventSource.connections.forEach((connection) => (connection.readyState = 2))
  dispatch(() => new Event('error'))
}

export function setHidden(hidden: boolean) {
  Object.defineProperty(document, 'hidden', { value: hidden, configurable: true })
  act(() => void document.dispatchEvent(new Event('visibilitychange')))
}

function dispatch(createEvent: () => Event) {
  act(() => FakeEventSource.connections.forEach((each) => each.dispatchEvent(createEvent())))
}
