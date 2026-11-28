package com.momo.savanger.api.revision;

import com.momo.savanger.api.util.SpecificationExecutorImpl;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Service;

@Service
public class RevisionRepositoryFragmentImpl extends
        SpecificationExecutorImpl<Revision, Long> implements
        RevisionRepositoryFragment {

    public RevisionRepositoryFragmentImpl(EntityManager entityManager) {
        super(entityManager, Revision.class, Long.class, Revision_.id);
    }
}
