-- The size is kept with the tweet, so that lists can leave room for the image without reading it.
alter table tweets
    add column image_width  int,
    add column image_height int,
    add constraint tweets_image_size_complete check ((image_width is null) = (image_height is null)),
    drop constraint tweets_content_check,
    add constraint tweets_not_empty check (content <> '' or image_width is not null);

create table tweet_images (
    tweet_id bigint primary key references tweets (id) on delete cascade,
    jpeg     bytea not null
);
