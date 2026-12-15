package com.aresa.feed.adapter.out.persistence;

import com.aresa.feed.application.port.out.FeedStore;
import com.aresa.feed.domain.Feed.Comment;
import com.aresa.feed.domain.Feed.Post;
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
    public List<Post> posts(UUID viewer, UUID company, int offset, int limit) {
        return jdbc.query(SELECT + """
                WHERE (CAST(? AS uuid) IS NULL OR p.company_id = ?)
                ORDER BY p.published_at DESC, p.id DESC LIMIT ? OFFSET ?
                """, PostgresFeed::mapPost, viewer, viewer, company, company, limit, offset);
    }

    @Override
    public Optional<Post> post(UUID viewer, UUID post) {
        return jdbc.query(SELECT + " WHERE p.id = ?", PostgresFeed::mapPost, viewer, viewer, post)
                .stream().findFirst();
    }

    @Override
    public Optional<UUID> postAuthor(UUID post) {
        return jdbc.query("SELECT author_id FROM feed_post WHERE id = ?",
                        (row, index) -> row.getObject("author_id", UUID.class), post)
                .stream().findFirst();
    }

    @Override
    public void create(UUID id, UUID actor, UUID company, String name, String authorLogoUrl, String body, String imageUrl, String imageAlt) {
        jdbc.update("""
                INSERT INTO feed_post(id, author_id, company_id, author_name, author_logo_url, body, image_url, image_alt)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?)
                """, id, actor, company, name, authorLogoUrl, body, imageUrl, imageAlt);
    }

    @Override
    public boolean update(UUID post, UUID actor, String body, String imageUrl, String imageAlt) {
        return jdbc.update("UPDATE feed_post SET body = ?, image_url = ?, image_alt = ? WHERE id = ? AND author_id = ?",
                body, imageUrl, imageAlt, post, actor) == 1;
    }

    @Override
    public boolean delete(UUID post, UUID actor) {
        return jdbc.update("DELETE FROM feed_post WHERE id = ? AND author_id = ?", post, actor) == 1;
    }

    @Override
    public boolean react(UUID post, UUID actor, boolean liked) {
        if (liked) {
            return jdbc.update("INSERT INTO feed_reaction(post_id, actor_id) VALUES (?, ?) ON CONFLICT DO NOTHING", post, actor) == 1;
        }
        jdbc.update("DELETE FROM feed_reaction WHERE post_id = ? AND actor_id = ?", post, actor);
        return false;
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
