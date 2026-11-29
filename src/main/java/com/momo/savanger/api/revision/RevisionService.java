package com.momo.savanger.api.revision;

import java.util.Optional;
import org.springframework.data.domain.Page;

public interface RevisionService {

    Revision findById(Long id);

    Optional<Revision> findByIdIfExists(Long id);

    Revision create(CreateRevisionDto dto);

    Page<Revision> search(RevisionQuery query);

}
