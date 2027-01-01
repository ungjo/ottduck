package com.ottduck.service.review;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.Iterator;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Pattern;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;

import com.ottduck.exception.InvalidReviewImageException;
import com.ottduck.mapper.review.ReviewMapper;

import lombok.extern.slf4j.Slf4j;

/** 리뷰 DB 변경과 파일 생명주기를 연결한다. 업로드 폴더는 프로필·배너와 공유한다. */
@Slf4j
@Service
public class ReviewImageStorage {
    private static final Pattern SAVED_NAME = Pattern.compile(
            "(?i)[0-9a-f]{8}-(?:[0-9a-f]{4}-){3}[0-9a-f]{12}\\.(?:jpe?g|png)");
    private final Path root;
    private final ReviewMapper reviewMapper;

    public ReviewImageStorage(@Value("${ottduck.upload.path}") String uploadPath, ReviewMapper reviewMapper) {
        this.root = Path.of(uploadPath).toAbsolutePath().normalize();
        this.reviewMapper = reviewMapper;
    }

    /** 첨부하지 않은 경우 null을 반환한다. DB 저장이 롤백되면 이번 요청의 파일만 제거한다. */
    String save(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            return null;
        }
        String original = file.getOriginalFilename();
        int dot = original == null ? -1 : original.lastIndexOf('.');
        if (dot <= 0) {
            throw new InvalidReviewImageException();
        }
        String ext = original.substring(dot + 1).toLowerCase(Locale.ROOT);
        if (!Set.of("jpg", "jpeg", "png").contains(ext) || !isValidImage(file, ext)) {
            throw new InvalidReviewImageException();
        }

        String name = UUID.randomUUID() + "." + ext;
        Path target = root.resolve(name);
        boolean created = false;
        boolean registered = false;
        try {
            Files.createDirectories(root);
            try (InputStream input = file.getInputStream();
                    OutputStream output = Files.newOutputStream(target, StandardOpenOption.CREATE_NEW)) {
                created = true;
                input.transferTo(output);
            }
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCompletion(int status) {
                    if (status == STATUS_ROLLED_BACK) {
                        removeFile(target);
                    }
                }
            });
            registered = true;
            return name;
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        } finally {
            // 복사 또는 트랜잭션 동기화 등록이 실패한 경우에는 생성한 파일만 즉시 정리한다.
            if (created && !registered) {
                removeFile(target);
            }
        }
    }

    /** DB 커밋 후에도 참조가 남거나 확인할 수 없는 파일은 보존한다. */
    public void removeAfterCommit(String name) {
        if (name == null || !SAVED_NAME.matcher(name).matches()) {
            return;
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCompletion(int status) {
                if (status != STATUS_COMMITTED) {
                    return;
                }
                try {
                    if (!reviewMapper.isImageInUse(name)) {
                        removeFile(root.resolve(name));
                    }
                } catch (RuntimeException e) {
                    log.warn("리뷰 이미지 참조 확인 실패, 파일 보존: {}", name, e);
                }
            }
        });
    }

    private void removeFile(Path target) {
        try {
            if (Files.isRegularFile(target, LinkOption.NOFOLLOW_LINKS)) {
                Files.deleteIfExists(target);
            }
        } catch (IOException | SecurityException e) {
            log.warn("리뷰 이미지 정리 실패: {}", target.getFileName(), e);
        }
    }

    private boolean isValidImage(MultipartFile file, String ext) {
        try (InputStream input = file.getInputStream();
                ImageInputStream imageInput = ImageIO.createImageInputStream(input)) {
            Iterator<ImageReader> readers = ImageIO.getImageReadersBySuffix(ext);
            if (imageInput == null || !readers.hasNext()) {
                return false;
            }
            ImageReader reader = readers.next();
            try {
                reader.setInput(imageInput);
                long pixels = (long) reader.getWidth(0) * reader.getHeight(0);
                return pixels <= 16_000_000L && reader.read(0) != null;
            } finally {
                reader.dispose();
            }
        } catch (IOException e) {
            return false;
        }
    }
}
