import { compose } from './stack.ts'

export default function startStack() {
  compose('up', '--build', '--detach')
}
