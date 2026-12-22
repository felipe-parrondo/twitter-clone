/** The one part of Node the tests need. Loading all of its types would let browser code use them too. */
declare module 'node:buffer' {
  export const File: typeof globalThis.File
}
