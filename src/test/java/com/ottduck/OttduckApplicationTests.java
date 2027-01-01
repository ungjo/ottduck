package com.ottduck;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.ottduck.dto.comment.CommentDTO;
import com.ottduck.dto.review.ReviewDTO;
import com.ottduck.mapper.admin.BadWordMapper;
import com.ottduck.mapper.comment.CommentMapper;
import com.ottduck.mapper.review.ReviewLikeMapper;
import com.ottduck.mapper.review.ReviewMapper;

import jakarta.servlet.RequestDispatcher;

@SpringBootTest(properties = {"spring.datasource.password=", "spring.sql.init.mode=never"})
@AutoConfigureMockMvc
class OttduckApplicationTests {

	@Autowired MockMvc mvc;

	// 시작 시 금칙어와 상세 화면 데이터를 실제 개발 DB에서 조회하지 않는다.
	@MockitoBean BadWordMapper badWordMapper;
	@MockitoBean ReviewMapper reviewMapper;
	@MockitoBean ReviewLikeMapper reviewLikeMapper;
	@MockitoBean CommentMapper commentMapper;

	@Test
	void contextLoads() {
	}

	@Test
	void missingReviewUsesNotFoundPage() throws Exception {
		mvc.perform(get("/review/48")).andExpect(status().isNotFound());
		String html = mvc.perform(get("/error").accept("text/html")
						.requestAttr(RequestDispatcher.ERROR_STATUS_CODE, 404))
				.andExpect(status().isNotFound()).andReturn().getResponse()
				.getContentAsString(StandardCharsets.UTF_8);
		assertThat(html).contains("존재하지 않거나 잘못된 주소입니다.");
	}

	@Test
	void uneditedReviewShowsOnlyCreationTime() throws Exception {
		assertThat(renderReview(null)).contains("2026-12-09 18:20 작성")
				.doesNotContain("수정됨", "review-edited");
	}

	@Test
	void editedReviewShowsBothTimes() throws Exception {
		assertThat(renderReview(LocalDateTime.of(2026, 12, 31, 9, 5)))
				.contains("2026-12-09 18:20 작성", "2026-12-31 09:05 수정됨");
	}

	@Test
	void deletedCommentDoesNotExposeAuthorOrTextAndKeepsNestedReplies() throws Exception {
		when(commentMapper.findByReviewId(48, null)).thenReturn(List.of(
				comment(1, 0, "삭제", 15), comment(2, 1, "삭제", 5), comment(3, 2, "정상", 4)));

		String html = renderReview(null);
		assertThat(html).contains("삭제된 댓글입니다.", "내용3", "작성자3")
				.doesNotContain("내용1", "작성자1", "내용2", "작성자2", "베스트 댓글");

		mvc.perform(get("/api/reviews/48/comments")).andExpect(status().isOk())
				.andExpect(jsonPath("$[0].commentId").value(1))
				.andExpect(jsonPath("$[0].memberId").value(0))
				.andExpect(jsonPath("$[0].memberName").doesNotExist())
				.andExpect(jsonPath("$[0].commentContent").doesNotExist())
				.andExpect(jsonPath("$[0].likeCount").value(0))
				.andExpect(jsonPath("$[0].likedByMe").value(false))
				.andExpect(jsonPath("$[0].best").value(false))
				.andExpect(jsonPath("$[0].replies[0].memberId").value(0))
				.andExpect(jsonPath("$[0].replies[0].memberName").doesNotExist())
				.andExpect(jsonPath("$[0].replies[0].commentContent").doesNotExist())
				.andExpect(jsonPath("$[0].replies[0].replies[0].commentContent").value("내용3"));
	}

	@Test
	void bestCommentsExcludeDeletedRowsAndRepliesBeforeTakingTopThree() throws Exception {
		when(commentMapper.findByReviewId(48, null)).thenReturn(List.of(
				comment(1, 0, "삭제", 99), comment(2, 1, "정상", 92), comment(3, 0, "정상", 1),
				comment(4, 0, "정상", 4), comment(5, 0, "정상", 3), comment(6, 0, "정상", 2)));

		String html = renderReview(null);
		assertThat(html).contains("베스트 댓글", "전체 댓글").doesNotContain("내용1", "작성자1");
		String best = html.substring(html.indexOf("베스트 댓글"), html.indexOf("전체 댓글"));
		assertThat(best).containsSubsequence("내용4", "내용5", "내용6").doesNotContain("내용2", "내용3");
	}

	@Test
	void countsOnlyVisibleCommentsAtEveryDepth() throws Exception {
		when(commentMapper.findByReviewId(48, null)).thenReturn(List.of(
				comment(1, 0, "삭제", 0), comment(2, 1, "정상", 0), comment(3, 2, "정상", 0)));
		assertThat(renderReview(null)).contains("<h3>댓글 2</h3>");

		when(commentMapper.findByReviewId(48, null)).thenReturn(List.of(
				comment(1, 0, "삭제", 0), comment(2, 1, "삭제", 0), comment(3, 2, "삭제", 0)));
		assertThat(renderReview(null)).contains("<h3>댓글 0</h3>");
	}

	private CommentDTO comment(int id, int parentId, String status, int likes) {
		return CommentDTO.builder().commentId(id).parentId(parentId).reviewId(48)
				.memberId(100 + id).memberName("작성자" + id).commentContent("내용" + id)
				.commentDeleteStatus(status).commentCreatedAt(LocalDateTime.of(2026, 12, 9, 18, id))
				.likeCount(likes).likedByMe(likes > 0).build();
	}

	private String renderReview(LocalDateTime updatedAt) throws Exception {
		ReviewDTO review = new ReviewDTO();
		review.setReviewId(48);
		review.setReviewTitle("표시 확인");
		review.setReviewContent("본문");
		review.setReviewCreatedAt(LocalDateTime.of(2026, 12, 9, 18, 20));
		review.setReviewUpdatedAt(updatedAt);
		when(reviewMapper.findById(48)).thenReturn(review);

		return mvc.perform(get("/review/48")).andExpect(status().isOk())
				.andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
	}
}
