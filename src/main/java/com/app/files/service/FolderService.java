package com.app.files.service;

import com.app.files.dto.FolderDto;
import com.app.files.entity.AccessTargetType;
import com.app.files.entity.FileAccessEntity;
import com.app.files.entity.FolderEntity;
import com.app.files.entity.SubjectType;
import com.app.files.entity.VisibilityType;
import com.app.files.repository.FolderRepository;
import com.app.platform.core.context.EntityModule;
import com.app.platform.core.exception.DeleteNotPossibleException;
import com.app.platform.core.exception.ForbiddenException;
import com.app.platform.core.query.criteria.SearchCriteria;
import com.app.platform.core.service.AbstractTreeService;
import com.app.platform.security.principal.SecurityUser;
import com.app.platform.security.provider.CurrentUserProvider;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

@Service
@EntityModule(entity = FolderEntity.class, dto = FolderDto.class, repository = FolderRepository.class)
public class FolderService extends AbstractTreeService<FolderEntity, FolderDto, String> {

    private final CurrentUserProvider currentUserProvider;

    public FolderService(CurrentUserProvider currentUserProvider) {
        this.currentUserProvider = currentUserProvider;
    }

    @Override
    protected SearchCriteria globalSpec() {
        SecurityUser user = currentUserProvider.get().orElse(null);
        return SearchCriteria.ofUser(user == null ? null : user.userId())
                .or(SearchCriteria.equal("visibility", VisibilityType.PUBLIC))
                .or(SearchCriteria.join(FileAccessEntity.class, "id", "targetId")
                        .where(SearchCriteria.equal("targetType", AccessTargetType.FOLDER)
                                .and(subjectsOf(user))
                                .and(SearchCriteria.isNull("expiresAt")
                                        .or(SearchCriteria.greater("expiresAt", LocalDateTime.now())))));
    }

    private SearchCriteria subjectsOf(SecurityUser user) {
        if (user == null) {
            return SearchCriteria.none();
        }
        SearchCriteria criteria = SearchCriteria.equal("subjectType", SubjectType.USER)
                .and(SearchCriteria.equal("subjectRef", user.userId()));
        for (String role : user.roles()) {
            criteria = criteria.or(SearchCriteria.equal("subjectType", SubjectType.ROLE)
                    .and(SearchCriteria.equal("subjectRef", role)));
        }
        return criteria;
    }

    @Override
    protected void preUpdate(FolderEntity folder, FolderEntity existing) {
        if (existing.getParentId() == null) {
            throw new ForbiddenException("Root folder cannot be modified");
        }
    }

    @Override
    protected void preDelete(FolderEntity folder) {
        if (folder.getParentId() == null) {
            throw new DeleteNotPossibleException("Root folder cannot be deleted");
        }
    }
}
