import { compose } from './stack.ts'

export default function stopStack() {
  compose('down', '--volumes')
}
