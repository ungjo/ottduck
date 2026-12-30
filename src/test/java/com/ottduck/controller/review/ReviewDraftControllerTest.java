package com.ottduck.controller.review;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import com.ottduck.dto.member.MemberDTO;
import com.ottduck.dto.review.ReviewDraftDTO;
import com.ottduck.mapper.review.ReviewDraftMapper;
import com.ottduck.service.review.ReviewDraftService;

/** 실제 글쓰기 화면의 JSON을 사용해 요청 변환과 작성자 판정을 검증한다. */
@ExtendWith(MockitoExtension.class)
class ReviewDraftControllerTest {

    private static final String NEW_DRAFT = """
            {"reviewDraftId":0,"reviewDraftTitle":"임시저장 테스트",
             "reviewDraftContent":"작성 중인 내용","reviewDraftRelated":"관련 작품"}
            """;

    @Mock private ReviewDraftMapper mapper;
    @InjectMocks private ReviewDraftService service;
    private MockMvc mvc;
    private final MemberDTO author = MemberDTO.builder().memberId(7).build();

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.standaloneSetup(new ReviewDraftController(service)).build();
    }

    private MockHttpServletRequestBuilder save(String json) {
        return post("/review/draft/save").contentType(MediaType.APPLICATION_JSON).content(json);
    }

    @Test
    void createsDraftWithoutMemberIdAndReturnsGeneratedId() throws Exception {
        doAnswer(call -> {
            ReviewDraftDTO draft = call.getArgument(0);
            assertEquals(7, draft.getMemberId());
            assertEquals("임시저장 테스트", draft.getReviewDraftTitle());
            assertEquals("작성 중인 내용", draft.getReviewDraftContent());
            assertEquals("관련 작품", draft.getReviewDraftRelated());
            draft.setReviewDraftId(42);
            return null;
        }).when(mapper).insertDraft(any());

        mvc.perform(save(NEW_DRAFT).sessionAttr("loginMember", author))
                .andExpect(status().isOk()).andExpect(content().string("42"));
        verify(mapper).countDraftByMemberId(7);
    }

    @Test
    void updatesExistingDraftInsteadOfInsertingAgain() throws Exception {
        when(mapper.updateDraft(any())).thenReturn(1);
        String json = """
                {"reviewDraftId":42,"reviewDraftTitle":"수정","reviewDraftContent":"고친 본문","reviewDraftRelated":""}
                """;
        mvc.perform(save(json).sessionAttr("loginMember", author))
                .andExpect(status().isOk()).andExpect(content().string("42"));
        verify(mapper).updateDraft(argThat(draft -> draft.getMemberId() == 7
                && draft.getReviewDraftId() == 42 && "고친 본문".equals(draft.getReviewDraftContent())));
        verify(mapper, never()).insertDraft(any());
    }

    @Test
    void onlyUsesSessionOwnerWhenUpdateCannotFindDraft() throws Exception {
        String json = """
                {"reviewDraftId":42,"memberId":99,"reviewDraftTitle":"수정"}
                """;
        mvc.perform(save(json).sessionAttr("loginMember", author))
                .andExpect(status().isNotFound()).andExpect(content().string("DRAFT_NOT_FOUND"));
        verify(mapper).updateDraft(argThat(draft -> draft.getMemberId() == 7 && draft.getReviewDraftId() == 42));
        verify(mapper, never()).insertDraft(any());
    }

    @Test
    void rejectsNewDraftWhenFiveAlreadyExist() throws Exception {
        when(mapper.countDraftByMemberId(7)).thenReturn(5);
        mvc.perform(save(NEW_DRAFT).sessionAttr("loginMember", author))
                .andExpect(status().isOk()).andExpect(content().string("MAX_LIMIT_EXCEEDED"));
        verify(mapper, never()).insertDraft(any());
    }

    @Test
    void requiresLoginBeforeSaving() throws Exception {
        mvc.perform(save(NEW_DRAFT))
                .andExpect(status().isUnauthorized()).andExpect(content().string("UNAUTHORIZED"));
        verifyNoInteractions(mapper);
    }
}
