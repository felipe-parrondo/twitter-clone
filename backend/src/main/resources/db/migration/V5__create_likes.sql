create table likes (
    tweet_id   bigint      not null references tweets (id) on delete cascade,
    user_id    bigint      not null references users (id) on delete cascade,
    created_at timestamptz not null,
    primary key (tweet_id, user_id) -- tweet first, so it also serves counting a tweet's likes
);

create index likes_user on likes (user_id);
