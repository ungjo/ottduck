package com.ottduck;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.ottduck.dto.review.ReviewDTO;
import com.ottduck.mapper.admin.BadWordMapper;
import com.ottduck.mapper.review.ReviewLikeMapper;
import com.ottduck.mapper.review.ReviewMapper;
import com.ottduck.service.comment.CommentService;

import jakarta.servlet.RequestDispatcher;

@SpringBootTest(properties = {"spring.datasource.password=", "spring.sql.init.mode=never"})
@AutoConfigureMockMvc
class OttduckApplicationTests {

	@Autowired MockMvc mvc;

	// 시작 시 금칙어와 상세 화면 데이터를 실제 개발 DB에서 조회하지 않는다.
	@MockitoBean BadWordMapper badWordMapper;
	@MockitoBean ReviewMapper reviewMapper;
	@MockitoBean ReviewLikeMapper reviewLikeMapper;
	@MockitoBean CommentService commentService;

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
