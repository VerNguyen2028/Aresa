package com.aresa.adapter.outbound.persistence;

import com.aresa.core.port.in.CandidateDirectory;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Component
class PostgresCandidateDirectory implements CandidateDirectory {
    private static final String SELECT = """
            select p.account_id, p.display_name,
                   case when coalesce(headline_visibility.level, 'PUBLIC') = 'PUBLIC' then p.headline end as headline,
                   case when coalesce(location_visibility.level, 'PUBLIC') = 'PUBLIC' then p.location end as location,
                   d.featured,
                   work.company_text,
                   case when coalesce(about_visibility.level, 'PUBLIC') = 'PUBLIC'
                        then p.about end as summary,
                   array(select s.name from skills s where s.account_id = p.account_id order by s.sort_order, s.id) as skills
            from candidate_directory d
            join profiles p on p.account_id = d.account_id
            left join field_visibility headline_visibility on headline_visibility.account_id = p.account_id
                and headline_visibility.field_name = 'headline'
            left join field_visibility location_visibility on location_visibility.account_id = p.account_id
                and location_visibility.field_name = 'location'
            left join field_visibility about_visibility on about_visibility.account_id = p.account_id
                and about_visibility.field_name = 'about'
            left join lateral (
                select e.company_text
                from experiences e
                where e.account_id = p.account_id and e.is_current
                order by e.start_date desc, e.id
                limit 1
            ) work on true
            where p.active
            """;

    private final JdbcTemplate jdbc;

    PostgresCandidateDirectory(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public List<Candidate> list() {
        return jdbc.query(SELECT + " order by d.featured desc, p.display_name, p.account_id",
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
            var openToWork = jdbc.query("""
                    select desired_role, location, work_mode
                    from job_seeking_preferences
                    where account_id = ? and enabled and audience = 'PUBLIC'
                    """, (rs, row) -> new OpenToWork(rs.getString(1), rs.getString(2), rs.getString(3)), accountId)
                    .stream().findFirst().orElse(null);
            return new Career(experience, education, openToWork);
        });
    }

    public Optional<byte[]> portrait(UUID accountId) {
        return jdbc.query("""
                select d.photo from candidate_directory d
                join profiles p on p.account_id = d.account_id
                where p.active and d.account_id = ?
                """, (rs, row) -> rs.getBytes(1), accountId).stream().findFirst();
    }

    private static Candidate candidate(ResultSet rs) throws SQLException {
        return new Candidate(rs.getObject("account_id", UUID.class), rs.getString("display_name"),
                rs.getString("headline"), rs.getString("location"), rs.getString("company_text"),
                rs.getString("summary"), List.of((String[]) rs.getArray("skills").getArray()),
                rs.getBoolean("featured"));
    }
}
