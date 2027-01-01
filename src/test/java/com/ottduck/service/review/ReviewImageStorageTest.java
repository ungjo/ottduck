package com.ottduck.service.review;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.util.List;
import java.util.UUID;

import javax.imageio.ImageIO;
import javax.sql.DataSource;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.multipart.MultipartFile;

import com.ottduck.dto.member.MemberDTO;
import com.ottduck.dto.review.ReviewDTO;
import com.ottduck.exception.BadWordDetectedException;
import com.ottduck.exception.InvalidReviewImageException;
import com.ottduck.mapper.member.MemberMapper;
import com.ottduck.mapper.review.ReviewMapper;
import com.ottduck.service.admin.BadWordService;
import com.ottduck.service.member.MemberService;
import com.ottduck.service.notification.NotificationsService;

/** 실제 업로드 경로·DB 대신 임시 폴더와 모의 JDBC 연결로 커밋/롤백을 확인한다. */
class ReviewImageStorageTest {
    @TempDir Path root;
    private final ReviewMapper mapper = mock(ReviewMapper.class);
    private final BadWordService words = mock(BadWordService.class);
    private final ReviewDTO input = new ReviewDTO();
    private ReviewImageStorage storage;
    private ReviewService reviews;
    private TransactionTemplate tx;
    private Path old;
    private String name;

    @BeforeEach
    void setUp() throws Exception {
        DataSource source = mock(DataSource.class);
        when(source.getConnection()).thenReturn(mock(Connection.class));
        tx = new TransactionTemplate(new DataSourceTransactionManager(source));
        storage = new ReviewImageStorage(root.toString(), mapper);
        reviews = new ReviewService(mapper, storage, null, null, null, null, null,
                null, words, mock(NotificationsService.class));
        name = UUID.randomUUID() + ".JPG";
        old = Files.writeString(root.resolve(name), "existing");
        ReviewDTO existing = new ReviewDTO();
        existing.setReviewId(48);
        existing.setMemberId(7);
        existing.setReviewImg(name);
        when(mapper.findByIdForUpdate(48)).thenReturn(existing);
        input.setReviewId(48);
        input.setReviewTitle("테스트");
        input.setImgFile(png());
    }

    private MockMultipartFile png() throws IOException {
        var bytes = new ByteArrayOutputStream();
        ImageIO.write(new BufferedImage(2, 2, BufferedImage.TYPE_INT_RGB), "png", bytes);
        return new MockMultipartFile("imgFile", "new.PNG", "image/png", bytes.toByteArray());
    }

    @Test
    void replacementWaitsForCommit() {
        tx.executeWithoutResult(status -> {
            reviews.update(input, List.of(1), 7);
            assertThat(old).exists();
            assertThat(root.resolve(input.getReviewImg())).exists();
            verify(mapper, never()).isImageInUse(anyString());
        });
        assertThat(old).doesNotExist();
        assertThat(root.resolve(input.getReviewImg())).isRegularFile();
        verify(mapper).update(input);
    }

    @Test
    void failedGenreSaveRollsBackNewImageOnly() {
        doThrow(new IllegalArgumentException()).when(mapper).insertReviewGenres(48, List.of(3));
        assertThatThrownBy(() -> tx.executeWithoutResult(s -> reviews.update(input, List.of(3), 7)))
                .isInstanceOf(IllegalArgumentException.class);
        assertThat(root.resolve(input.getReviewImg())).doesNotExist();
        assertThat(old).exists();
    }

    @Test
    void interruptedCopyRemovesPartialFileOnly() throws IOException {
        MultipartFile file = mock(MultipartFile.class);
        when(file.getOriginalFilename()).thenReturn("upload.png");
        // 검증은 통과하고 실제 복사 도중 I/O 오류가 발생한다.
        InputStream broken = mock(InputStream.class);
        when(broken.transferTo(any())).thenThrow(new IOException("읽기 실패"));
        when(file.getInputStream()).thenReturn(png().getInputStream(), broken);
        input.setImgFile(file);

        assertThatThrownBy(() -> tx.executeWithoutResult(s -> reviews.update(input, null, 7)))
                .isInstanceOf(UncheckedIOException.class);
        assertThat(root).isDirectoryContaining(p -> p.equals(old)).isDirectoryNotContaining(p -> !p.equals(old));
        verify(mapper, never()).update(any());
    }

    @Test
    void failedInsertCleansUpNewImage() {
        doThrow(new IllegalArgumentException()).when(mapper).write(input);
        assertThatThrownBy(() -> tx.executeWithoutResult(s -> reviews.write(input, null)))
                .isInstanceOf(IllegalArgumentException.class);
        assertThat(root.resolve(input.getReviewImg())).doesNotExist();
    }

    @Test
    void noAttachmentPreservesOldImageAndIgnoresSubmittedNames() {
        input.setImgFile(null);
        input.setReviewImg("untrusted.png");
        tx.executeWithoutResult(s -> reviews.update(input, null, 7));
        assertThat(input.getReviewImg()).isEqualTo(name);
        assertThat(old).exists();
        tx.executeWithoutResult(s -> reviews.write(input, null));
        assertThat(input.getReviewImg()).isNull();
    }

    @Test
    void failedValidationAndUnauthorizedEditLeaveFilesAlone() {
        assertThatThrownBy(() -> tx.executeWithoutResult(s -> reviews.update(input, null, 9)))
                .isInstanceOf(IllegalStateException.class);
        input.setImgFile(new MockMultipartFile("imgFile", "bad.jpg", "image/jpeg", new byte[]{1}));
        assertThatThrownBy(() -> tx.executeWithoutResult(s -> reviews.update(input, null, 7)))
                .isInstanceOf(InvalidReviewImageException.class);
        doThrow(new BadWordDetectedException("금칙어")).when(words).validateContent("테스트");
        assertThatThrownBy(() -> tx.executeWithoutResult(s -> reviews.update(input, null, 7)))
                .isInstanceOf(BadWordDetectedException.class);
        verify(mapper, never()).update(any());
        assertThat(root).isDirectoryContaining(p -> p.equals(old)).isDirectoryNotContaining(p -> !p.equals(old));
    }

    @Test
    void ownerDeleteAndRollback() {
        tx.executeWithoutResult(s -> {
            reviews.delete(48, 7);
            s.setRollbackOnly();
        });
        assertThat(old).exists();
        tx.executeWithoutResult(s -> reviews.delete(48, 7));
        verify(mapper, times(2)).delete(48);
        assertThat(old).doesNotExist();
    }

    @Test
    void adminAndReportDeleteCleanUpOnlyAfterCommit() throws IOException {
        tx.executeWithoutResult(s -> reviews.deleteByAdmin(48));
        assertThat(old).doesNotExist();
        Files.writeString(old, "existing");
        tx.executeWithoutResult(s -> reviews.deleteReportedReview(48));
        assertThat(old).doesNotExist();
    }

    @Test
    void withdrawalCascadePreservesSharedImages() throws IOException {
        var members = mock(MemberMapper.class);
        when(members.findById(7)).thenReturn(MemberDTO.builder().memberId(7).build());
        String shared = UUID.randomUUID() + ".jpeg";
        Path other = Files.createFile(root.resolve(shared));
        when(mapper.findImagesByMemberForUpdate(7)).thenReturn(List.of(name, shared));
        when(mapper.isImageInUse(shared)).thenReturn(true);
        var accounts = new MemberService(members, null, null, mapper, storage, null, null);
        tx.executeWithoutResult(s -> accounts.approveWithdraw(7));
        assertThat(old).doesNotExist();
        assertThat(other).exists();
    }

    @Test
    void unsafeNamesAndReferenceCheckFailurePreserveFiles() throws IOException {
        Path legacy = Files.createFile(root.resolve("default.jpg"));
        when(mapper.isImageInUse(name)).thenThrow(new IllegalStateException("조회 실패"));
        tx.executeWithoutResult(s -> {
            storage.removeAfterCommit("default.jpg");
            storage.removeAfterCommit("../" + name);
            storage.removeAfterCommit(old.toString());
            storage.removeAfterCommit(name);
        });
        verify(mapper, only()).isImageInUse(name);
        assertThat(old).exists();
        assertThat(legacy).exists();
    }
}
