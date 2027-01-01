package com.ottduck.controller.review;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import com.ottduck.dto.member.MemberDTO;
import com.ottduck.exception.ReviewNotFoundException;
import com.ottduck.service.review.ReviewService;

/** 삭제된 게시글의 상세·수정 주소가 HTTP 404를 반환하는지 확인한다. */
class ReviewNotFoundTest {
    @Test
    void missingReviewReturnsNotFound() throws Exception {
        ReviewService service = mock(ReviewService.class);
        when(service.findById(48)).thenThrow(new ReviewNotFoundException("삭제된 글"));
        var controller = new ReviewController(null, service, null, null);
        var mvc = MockMvcBuilders.standaloneSetup(controller).build();

        mvc.perform(get("/review/48")).andExpect(status().isNotFound());
        mvc.perform(get("/review/48/update")
                .sessionAttr("loginMember", MemberDTO.builder().memberId(7).build()))
                .andExpect(status().isNotFound());
    }
}
