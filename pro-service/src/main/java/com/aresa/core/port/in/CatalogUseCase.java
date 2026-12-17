package com.aresa.core.port.in;

import java.util.List;
import java.util.UUID;

import com.aresa.core.model.Certificate;
import com.aresa.core.model.Education;
import com.aresa.core.model.FeaturedReference;
import com.aresa.core.model.Skill;

public interface CatalogUseCase {

    List<Skill> listSkills(UUID ownerId);

    Skill addSkill(UUID ownerId, String name);

    void removeSkill(UUID ownerId, UUID skillId);

    List<Education> listEducation(UUID ownerId);

    Education addEducation(Education e);

    Education updateEducation(UUID ownerId, UUID id, Education values);

    void removeEducation(UUID ownerId, UUID id);

    Certificate addCertificate(Certificate c);

    List<Certificate> listCertificates(UUID ownerId);

    List<FeaturedReference> listFeatured(UUID ownerId);

    FeaturedReference addFeatured(FeaturedReference ref);

    void removeFeatured(UUID ownerId, UUID id);
}
