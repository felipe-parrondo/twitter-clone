package com.flock.twitter.user;

import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {

    boolean existsByEmail(String email);

    boolean existsByUsername(String username);

    Optional<User> findByEmail(String email);

    @Query("select u.id from User u where u.username = :username")
    Optional<Long> findIdByUsername(String username);

    @Query("""
            select new com.flock.twitter.user.ProfileResponse(
                u.username, u.displayName, u.bio, u.createdAt,
                (select count(*) from Follow f where f.followeeId = u.id),
                (select count(*) from Follow f where f.followerId = u.id),
                exists(select 1 from Follow mine where mine.followerId = :viewerId and mine.followeeId = u.id))
            from User u where u.username = :username
            """)
    Optional<ProfileResponse> findProfile(String username, long viewerId);

    /** Matches inside usernames and names. Usernames that start with the text come first. */
    @Query("""
            select new com.flock.twitter.user.UserSummary(
                u.username, u.displayName, u.bio,
                exists(select 1 from Follow mine where mine.followerId = :viewerId and mine.followeeId = u.id))
            from User u
            where u.username like concat('%', :text, '%') escape '\\'
                or lower(u.displayName) like concat('%', :text, '%') escape '\\'
            order by case when u.username like concat(:text, '%') escape '\\' then 0 else 1 end, u.username
            """)
    List<UserSummary> search(String text, long viewerId, Limit limit);
}
