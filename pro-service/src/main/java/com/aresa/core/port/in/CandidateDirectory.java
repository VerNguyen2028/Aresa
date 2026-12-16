package com.aresa.core.port.in;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CandidateDirectory {
    List<Candidate> list();
    Optional<Candidate> find(UUID accountId);
    Optional<Career> career(UUID accountId);
    Optional<byte[]> portrait(UUID accountId);

    record Candidate(UUID accountId, String name, String headline, String location, String company,
            String summary, List<String> skills, boolean featured) {}
    record Career(List<Experience> experience, List<Education> education, OpenToWork openToWork) {}
    record OpenToWork(String desiredRole, String location, String workMode) {}
    record Experience(String title, String company, String description, LocalDate startDate, LocalDate endDate) {}
    record Education(String school, String degree, String major, Integer startYear, Integer endYear) {}
}
