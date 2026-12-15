package com.aresa.adapter.outbound.persistence;

import com.aresa.adapter.outbound.med.MedMediaClient;
import com.aresa.core.port.in.CandidateDirectory;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Component
class PostgresCandidateDirectory implements CandidateDirectory {
    private static final String SELECT = """
            select p.account_id, p.display_name, p.headline, p.location, coalesce(d.featured, true) as featured,
                   work.company_text, work.description,
                   array(select s.name from skills s where s.account_id = p.account_id order by s.sort_order, s.id) as skills
            from profiles p
            left join candidate_directory d on d.account_id = p.account_id
            left join lateral (
                select e.company_text, e.description
                from experiences e
                where e.account_id = p.account_id and e.is_current
                order by e.start_date desc, e.id
                limit 1
            ) work on true
            where p.active
            """;

    private final JdbcTemplate jdbc;
    private final MedMediaClient medClient;

    PostgresCandidateDirectory(JdbcTemplate jdbc) {
        this(jdbc, null);
    }

    @Autowired
    PostgresCandidateDirectory(JdbcTemplate jdbc, MedMediaClient medClient) {
        this.jdbc = jdbc;
        this.medClient = medClient;
    }

    public List<Candidate> list() {
        return jdbc.query(SELECT + " order by coalesce(d.featured, true) desc, p.display_name, p.account_id",
                (rs, row) -> candidate(rs));
    }

    public Optional<Candidate> find(UUID accountId) {
        return jdbc.query(SELECT + " and p.account_id = ?", (rs, row) -> candidate(rs), accountId)
                .stream().findFirst();
    }

    public Optional<Career> career(UUID accountId) {
        return find(accountId).map(candidate -> {
            var experience = jdbc.query("""
                    select title, company_text, description, start_date, end_date
                    from experiences where account_id = ?
                    order by start_date desc, id
                    """, (rs, row) -> new Experience(rs.getString(1), rs.getString(2), rs.getString(3),
                    rs.getObject(4, LocalDate.class), rs.getObject(5, LocalDate.class)), accountId);
            var education = jdbc.query("""
                    select school_text, degree, major, start_year, end_year
                    from education where account_id = ?
                    order by end_year desc, id
                    """, (rs, row) -> new Education(rs.getString(1), rs.getString(2), rs.getString(3),
                    rs.getObject(4, Integer.class), rs.getObject(5, Integer.class)), accountId);
            return new Career(experience, education);
        });
    }

    public Optional<byte[]> portrait(UUID accountId) {
        Optional<UUID> avatarFileId = jdbc.query("""
                select avatar_file_id from profiles where active and account_id = ?
                """, (rs, row) -> rs.getObject(1, UUID.class), accountId).stream().findFirst();
        if (avatarFileId.isPresent() && medClient != null) {
            Optional<byte[]> fetched = medClient.fetch(avatarFileId.get());
            if (fetched.isPresent()) {
                return fetched;
            }
        }
        return jdbc.query("""
                select d.photo from candidate_directory d
                join profiles p on p.account_id = d.account_id
                where p.active and d.account_id = ?
                """, (rs, row) -> rs.getBytes(1), accountId).stream()
                .filter(bytes -> bytes != null && bytes.length > 0)
                .findFirst();
    }

    private static Candidate candidate(ResultSet rs) throws SQLException {
        return new Candidate(rs.getObject("account_id", UUID.class), rs.getString("display_name"),
                rs.getString("headline"), rs.getString("location"), rs.getString("company_text"),
                rs.getString("description"), List.of((String[]) rs.getArray("skills").getArray()),
                rs.getBoolean("featured"));
    }
}
