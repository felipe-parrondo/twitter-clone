alter table notifications
    drop constraint notifications_type_check,
    drop constraint notifications_tweet_only_for_likes,
    add constraint notifications_type_known check (type in ('FOLLOW', 'LIKE', 'REPLY')),
    add constraint notifications_tweet_unless_follow check ((type = 'FOLLOW') = (tweet_id is null));
