import { screen, waitFor, within } from '@testing-library/react'
import { http, HttpResponse } from 'msw'
import { expect, it } from 'vitest'
import type { Tweet } from '@/features/tweets/tweets'
import { ada, grace, pageOf, tweetBy } from '@/test/data'
import { renderApp } from '@/test/renderApp'
import { problem, server } from '@/test/server'

/** Serves one tweet's page. The replies array may change while the test runs. */
function serveThread(tweet: Tweet, { ancestors = [] as Tweet[], replies = [] as Tweet[] } = {}) {
  server.use(
    http.get(`/api/tweets/${tweet.id}/thread`, () =>
      HttpResponse.json({ ancestors, tweet: { ...tweet, replyCount: replies.length } }),
    ),
    http.get(`/api/tweets/${tweet.id}/replies`, () => HttpResponse.json(pageOf(replies))),
  )
}

it('opens a tweet from the timeline and posts a reply', async () => {
  const question = tweetBy(grace, 'Tea or coffee?')
  const replies: Tweet[] = []
  let form: FormData | undefined
  serveThread(question, { replies })
  server.use(
    http.get('/api/timeline', () => HttpResponse.json(pageOf([question]))),
    http.post('/api/tweets', async ({ request }) => {
      form = await request.formData()
      replies.unshift(tweetBy(ada, 'Tea, always', question))
      return HttpResponse.json(replies[0], { status: 201 })
    }),
  )
  const user = renderApp('/', { as: ada })

  await user.click(await screen.findByRole('link', { name: 'Reply, 0 replies' }))
  const composer = await screen.findByLabelText('Reply to @grace')
  expect(composer).toHaveFocus()
  expect(await screen.findByText('No replies yet')).toBeInTheDocument()

  await user.type(composer, 'Tea, always')
  await user.click(screen.getByRole('button', { name: 'Reply' }))

  await waitFor(() => expect(composer).toHaveValue(''))
  expect(form!.get('content')).toBe('Tea, always')
  expect(form!.get('replyToId')).toBe(String(question.id))
  const [main, reply] = await screen.findAllByRole('article')
  expect(within(main).getByRole('link', { name: 'Reply, 1 reply' })).toBeInTheDocument()
  expect(reply).toHaveTextContent('Tea, always')
})

it('shows the conversation above a reply, in order', async () => {
  const first = tweetBy(ada, 'Tea or coffee?')
  const second = tweetBy(grace, 'Tea', first)
  const main = tweetBy(ada, 'Why?', second)
  serveThread(main, { ancestors: [first, second], replies: [tweetBy(grace, 'Biscuits', main)] })
  renderApp(`/t/${main.id}`, { as: ada })

  await screen.findByText('Biscuits')
  const tweets = screen.getAllByRole('article').map((tweet) => tweet.textContent)
  expect(tweets).toEqual([
    expect.stringContaining('Tea or coffee?'),
    expect.stringContaining('Tea'),
    expect.stringContaining('Why?'),
    expect.stringContaining('Biscuits'),
  ])
})

it('says what a reply answers when it is shown on its own', async () => {
  const reply = tweetBy(ada, 'Tea', tweetBy(grace, 'Tea or coffee?'))
  server.use(http.get('/api/timeline', () => HttpResponse.json(pageOf([reply]))))
  renderApp('/', { as: ada })

  expect(await screen.findByText('Replying to @grace')).toBeInTheDocument()
})

it('goes up the conversation after deleting the tweet on the page', async () => {
  const question = tweetBy(grace, 'Tea or coffee?')
  const answer = tweetBy(ada, 'Coffee', question)
  serveThread(question)
  serveThread(answer, { ancestors: [question], replies: [tweetBy(grace, 'Traitor', answer)] })
  server.use(http.delete(`/api/tweets/${answer.id}`, () => new HttpResponse(null, { status: 204 })))
  const user = renderApp(`/t/${answer.id}`, { as: ada })

  await user.click(await screen.findByRole('button', { name: 'Delete tweet' }))
  expect(screen.getByRole('dialog')).toHaveTextContent('along with the replies to it')
  await user.click(screen.getByRole('button', { name: 'Delete' }))

  expect(await screen.findByText('No replies yet')).toBeInTheDocument()
  expect(screen.getByText('Tea or coffee?')).toBeInTheDocument()
  expect(screen.queryByText('Coffee')).not.toBeInTheDocument()
})

it('says when a tweet no longer exists', async () => {
  server.use(http.get('/api/tweets/404/thread', () => problem(404, 'That tweet no longer exists.')))
  renderApp('/t/404', { as: ada })

  expect(await screen.findByRole('alert')).toHaveTextContent('That tweet no longer exists.')
})
