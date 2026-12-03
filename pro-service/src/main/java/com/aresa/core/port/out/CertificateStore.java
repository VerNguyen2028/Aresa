package com.aresa.core.port.out;

import java.util.List;
import java.util.UUID;

import com.aresa.core.model.Certificate;

public interface CertificateStore {

    <S extends Certificate> S save(S entity);

    List<Certificate> findByAccountId(UUID accountId);
}
