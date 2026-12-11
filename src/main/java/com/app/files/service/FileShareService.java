package com.app.files.service;

import com.app.files.dto.FileShareDto;
import com.app.files.entity.FileShareEntity;
import com.app.files.repository.FileShareRepository;
import com.app.platform.core.context.EntityModule;
import com.app.platform.core.exception.ForbiddenException;
import com.app.platform.core.exception.ItemNotFoundException;
import com.app.platform.core.service.AbstractCrudService;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.HexFormat;

@Service
@EntityModule(entity = FileShareEntity.class, dto = FileShareDto.class, repository = FileShareRepository.class)
public class FileShareService extends AbstractCrudService<FileShareEntity, FileShareDto, String> {

    private final SecureRandom random = new SecureRandom();

    @Override
    protected void preCreate(FileShareEntity share) {
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        String token = "fs_" + HexFormat.of().formatHex(bytes);

        share.setToken(token);
        share.setTokenHash(sha256(token));
        share.setUseCount(0L);
        share.setRevoked(false);
    }

    public void revoke(String id) {
        FileShareEntity share = getById(id)
                .orElseThrow(() -> new ItemNotFoundException("Unknown share " + id));
        share.setRevoked(true);
        repository().save(share);
    }

    public FileShareEntity consume(String token) {
        FileShareEntity share = ((FileShareRepository) repository()).findByTokenHash(sha256(token))
                .orElseThrow(() -> new ItemNotFoundException("Unknown share token"));
        if (Boolean.TRUE.equals(share.getRevoked())) {
            throw new ForbiddenException("Share is revoked");
        }
        if (share.getExpiresAt() != null && share.getExpiresAt().isBefore(LocalDateTime.now())) {
            throw new ForbiddenException("Share is expired");
        }
        if (((FileShareRepository) repository()).tryConsume(share.getId()) == 0) {
            throw new ForbiddenException("Share usage limit is reached");
        }
        return share;
    }

    private static String sha256(String value) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
