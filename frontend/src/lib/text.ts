/** Counts characters as the API and database do: an emoji such as 🐦 is one, not two. */
export function countCharacters(text: string) {
  return [...text].length
}
