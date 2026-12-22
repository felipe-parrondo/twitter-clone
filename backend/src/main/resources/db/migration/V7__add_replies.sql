-- A reply is a tweet that points at the one it answers. Deleting a tweet deletes the replies to it.
alter table tweets add column parent_id bigint references tweets (id) on delete cascade;

-- Serves counting a tweet's replies, and listing them newest first.
create index tweets_replies_newest_first on tweets (parent_id, created_at desc, id desc)
    where parent_id is not null;
