package com.aresa.adapter.outbound.persistence;

import javax.sql.DataSource;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class RecruitmentThreadMigration implements ApplicationRunner {
    private final DataSource dataSource;

    public RecruitmentThreadMigration(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments arguments) {
        new ResourceDatabasePopulator(new ClassPathResource("recruitment-thread-migration.sql")).execute(dataSource);
    }
}
