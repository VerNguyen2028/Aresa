package com.aresa.feed.adapter.out.persistence;

import com.aresa.feed.application.port.out.FeedStore;
import com.aresa.feed.domain.Feed.Comment;
import com.aresa.feed.domain.Feed.Post;
import com.aresa.feed.domain.PostImage;
import com.aresa.feed.domain.ModerationPost;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class PostgresFeed implements FeedStore {
    private static final String SELECT = """
            SELECT p.id, p.company_id, p.author_name, p.body, p.published_at,
                   p.author_logo_url, p.image_url, p.image_alt,
                   (SELECT count(*) FROM feed_reaction r WHERE r.post_id = p.id) AS likes,
                   (SELECT count(*) FROM feed_comment c WHERE c.post_id = p.id) AS comments,
                   EXISTS (SELECT 1 FROM feed_reaction r WHERE r.post_id = p.id AND r.actor_id = ?) AS liked,
                   coalesce(p.author_id = ?, false) AS own
            FROM feed_post p
            """;
    private final JdbcTemplate jdbc;

    public PostgresFeed(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    @Override
    public List<Post> posts(UUID viewer, UUID company, UUID author, boolean withImage, int offset, int limit) {
        return jdbc.query(SELECT + """
                WHERE p.removed_at IS NULL AND (CAST(? AS uuid) IS NULL OR p.company_id = ?)
                  AND (CAST(? AS uuid) IS NULL OR (p.author_id = ? AND p.company_id IS NULL))
                  AND (NOT ? OR p.image_url IS NOT NULL)
                ORDER BY p.published_at DESC, p.id DESC LIMIT ? OFFSET ?
                """, PostgresFeed::mapPost, viewer, viewer, company, company, author, author, withImage, limit, offset);
    }

    @Override
    public Optional<Post> post(UUID viewer, UUID post) {
        return jdbc.query(SELECT + " WHERE p.id = ? AND p.removed_at IS NULL", PostgresFeed::mapPost, viewer, viewer, post)
                .stream().findFirst();
    }

    @Override
    public void create(UUID id, UUID actor, UUID company, String name, String body, PostImage image) {
        jdbc.update("""
                INSERT INTO feed_post(id, author_id, company_id, author_name, body,
                                      image_url, image_content_type, image_bytes)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?)
                """, id, actor, company, name, body,
                image == null ? null : "/api/services/feed/posts/" + id + "/image",
                image == null ? null : image.contentType(), image == null ? null : image.bytes());
    }

    @Override
    public Optional<PostImage> image(UUID post) {
        return jdbc.query("""
                SELECT image_content_type, image_bytes FROM feed_post WHERE id = ? AND removed_at IS NULL AND image_bytes IS NOT NULL
                """, (row, index) -> new PostImage(row.getString("image_content_type"), row.getBytes("image_bytes")), post)
                .stream().findFirst();
    }

    @Override
    public boolean update(UUID post, UUID actor, String body) {
        return jdbc.update("UPDATE feed_post SET body = ? WHERE id = ? AND author_id = ? AND removed_at IS NULL", body, post, actor) == 1;
    }

    @Override
    public boolean delete(UUID post, UUID actor) {
        return jdbc.update("""
                UPDATE feed_post SET removed_at = now() WHERE id = ? AND author_id = ? AND removed_at IS NULL
                """, post, actor) == 1;
    }

    @Override
    public Optional<ModerationPost> moderationPost(UUID post) {
        return jdbc.query("""
                SELECT id, author_id, company_id, removed_at IS NOT NULL AS removed FROM feed_post WHERE id = ?
                """, (row, index) -> new ModerationPost(row.getObject("id", UUID.class),
                        row.getObject("author_id", UUID.class), row.getObject("company_id", UUID.class),
                        row.getBoolean("removed")), post).stream().findFirst();
    }

    @Override
    public void removeModeratedPost(UUID post) {
        jdbc.update("UPDATE feed_post SET removed_at = now() WHERE id = ? AND removed_at IS NULL", post);
    }

    @Override
    public void react(UUID post, UUID actor, boolean liked) {
        if (liked) {
            jdbc.update("INSERT INTO feed_reaction(post_id, actor_id) VALUES (?, ?) ON CONFLICT DO NOTHING", post, actor);
        } else {
            jdbc.update("DELETE FROM feed_reaction WHERE post_id = ? AND actor_id = ?", post, actor);
        }
    }

    @Override
    public List<Comment> comments(UUID post, int offset, int limit) {
        return jdbc.query("""
                SELECT id, author_name, body, created_at FROM feed_comment WHERE post_id = ?
                ORDER BY created_at DESC, id DESC LIMIT ? OFFSET ?
                """, PostgresFeed::mapComment, post, limit, offset);
    }

    @Override
    public Comment comment(UUID post, UUID actor, String name, String body) {
        return jdbc.queryForObject("""
                INSERT INTO feed_comment(id, post_id, author_id, author_name, body)
                VALUES (?, ?, ?, ?, ?) RETURNING id, author_name, body, created_at
                """, PostgresFeed::mapComment, UUID.randomUUID(), post, actor, name, body);
    }

    private static Post mapPost(ResultSet row, int index) throws SQLException {
        return new Post(row.getObject("id", UUID.class), row.getObject("company_id", UUID.class),
                row.getString("author_name"), row.getString("body"), row.getTimestamp("published_at").toInstant(),
                row.getLong("likes"), row.getLong("comments"), row.getBoolean("liked"), row.getBoolean("own"),
                row.getString("author_logo_url"), row.getString("image_url"), row.getString("image_alt"));
    }

    private static Comment mapComment(ResultSet row, int index) throws SQLException {
        return new Comment(row.getObject("id", UUID.class), row.getString("author_name"), row.getString("body"),
                row.getTimestamp("created_at").toInstant());
    }
}
