create table follows (
    follower_id bigint      not null references users (id) on delete cascade,
    followee_id bigint      not null references users (id) on delete cascade,
    created_at  timestamptz not null,
    primary key (follower_id, followee_id), -- also answers "who does this user follow?" for the timeline
    constraint follows_not_self check (follower_id <> followee_id)
);

create index follows_followers_newest_first on follows (followee_id, created_at desc, follower_id desc);
create index follows_following_newest_first on follows (follower_id, created_at desc, followee_id desc);
