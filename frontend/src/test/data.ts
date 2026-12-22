import type { Account } from '@/features/auth/session'
import type { Tweet } from '@/features/tweets/tweets'
import type { Profile } from '@/features/users/users'

export const ada: Account = {
  email: 'ada@example.com',
  username: 'ada',
  displayName: 'Ada Lovelace',
  bio: '',
}

export const grace = { username: 'grace', displayName: 'Grace Hopper' }

export function profileOf(user: { username: string; displayName: string }): Profile {
  return {
    ...user,
    bio: '',
    joinedAt: '2026-01-15T12:00:00Z',
    followerCount: 0,
    followingCount: 0,
    followedByMe: false,
  }
}

let nextId = 1

export function tweetBy(author: Tweet['author'], content: string): Tweet {
  const { username, displayName } = author
  return {
    id: nextId++,
    content,
    createdAt: '2026-01-15T12:00:00Z',
    author: { username, displayName },
  }
}

export function pageOf<T>(items: T[], nextCursor: string | null = null) {
  return { items, nextCursor }
}
