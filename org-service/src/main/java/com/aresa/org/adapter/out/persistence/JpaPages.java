package com.aresa.org.adapter.out.persistence;

import com.aresa.org.application.dto.PageResponse;
import org.springframework.data.domain.Page;

final class JpaPages {
    private JpaPages() {}

    static <T> PageResponse<T> result(Page<T> page) {
        return new PageResponse<>(page.getContent(), page.getTotalElements(), page.getNumber(),
                page.getSize(), page.getTotalPages());
    }
}
