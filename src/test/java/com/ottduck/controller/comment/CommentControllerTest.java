package com.ottduck.controller.comment;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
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

import com.ottduck.dto.comment.CommentDTO;
import com.ottduck.dto.member.MemberDTO;
import com.ottduck.exception.BadWordDetectedException;
import com.ottduck.mapper.comment.CommentLikeMapper;
import com.ottduck.mapper.comment.CommentMapper;
import com.ottduck.mapper.review.ReviewMapper;
import com.ottduck.service.admin.BadWordService;
import com.ottduck.service.comment.CommentService;

@ExtendWith(MockitoExtension.class)
class CommentControllerTest {

    @Mock private CommentMapper comments;
    @Mock private CommentLikeMapper likes;
    @Mock private ReviewMapper reviews;
    @Mock private BadWordService badWords;
    @InjectMocks private CommentService service;
    private MockMvc mvc;
    private final MemberDTO author = MemberDTO.builder().memberId(7).build();

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.standaloneSetup(new CommentController(service)).build();
    }

    private MockHttpServletRequestBuilder create(String body) {
        return post("/api/reviews/42/comments").contentType(MediaType.APPLICATION_JSON).content(body);
    }

    private MockHttpServletRequestBuilder update(String body) {
        return put("/api/reviews/comments/12").contentType(MediaType.APPLICATION_JSON).content(body);
    }

    private CommentDTO existing(int owner) {
        return CommentDTO.builder().commentId(12).memberId(owner).reviewId(42)
                .commentContent("원문").commentDeleteStatus("정상").build();
    }

    @Test
    void acceptsBrowserCommentPayloadWithoutServerFields() throws Exception {
        mvc.perform(create("""
                {"commentContent":"첫 댓글","parentId":0}
                """).sessionAttr("loginMember", author)).andExpect(status().isCreated());

        verify(comments).insertComment(argThat(c -> c.getParentId() == 0 && c.getCommentId() == 0
                && c.getMemberId() == 7 && c.getReviewId() == 42 && "첫 댓글".equals(c.getCommentContent())));
    }

    @Test
    void acceptsBrowserReplyPayload() throws Exception {
        when(comments.findById(12)).thenReturn(existing(9));
        mvc.perform(create("""
                {"commentContent":"답글","parentId":12}
                """).sessionAttr("loginMember", author)).andExpect(status().isCreated());

        verify(comments).insertComment(argThat(c -> c.getParentId() == 12 && c.getReviewId() == 42
                && c.getMemberId() == 7 && "답글".equals(c.getCommentContent())));
    }

    @Test
    void rejectsMissingParentOrParentFromAnotherReview() throws Exception {
        CommentDTO parent = existing(9);
        parent.setReviewId(81);
        when(comments.findById(12)).thenReturn(null, parent);
        String body = "{\"commentContent\":\"답글\",\"parentId\":12}";
        mvc.perform(create(body).sessionAttr("loginMember", author)).andExpect(status().isBadRequest());
        mvc.perform(create(body).sessionAttr("loginMember", author)).andExpect(status().isBadRequest());
        verify(comments, never()).insertComment(any());
    }

    @Test
    void missingParentMeansTopLevelAndClientCannotSupplyServerFields() throws Exception {
        mvc.perform(create("""
                {"commentContent":"내용","commentId":81,"memberId":9,"reviewId":8,"likeCount":99}
                """).sessionAttr("loginMember", author)).andExpect(status().isCreated());

        verify(comments).insertComment(argThat(c -> c.getParentId() == 0 && c.getCommentId() == 0
                && c.getMemberId() == 7 && c.getReviewId() == 42 && c.getLikeCount() == 0));
    }

    @Test
    void editsReplyUsingOnlyTextAndPreservesItsParent() throws Exception {
        CommentDTO reply = existing(7);
        reply.setParentId(2);
        when(comments.findById(12)).thenReturn(reply);

        mvc.perform(update("""
                {"commentContent":"변경한 답글"}
                """).sessionAttr("loginMember", author)).andExpect(status().isOk());

        verify(comments).updateComment(reply);
        assertThat(reply.getParentId()).isEqualTo(2);
        assertThat(reply.getCommentContent()).isEqualTo("변경한 답글");
    }

    @Test
    void requiresLoginForBothRequests() throws Exception {
        String body = "{\"commentContent\":\"내용\"}";
        mvc.perform(create(body)).andExpect(status().isUnauthorized());
        mvc.perform(update(body)).andExpect(status().isUnauthorized());
        verifyNoInteractions(comments);
    }

    @Test
    void rejectsEmptyContentBeforeWriting() throws Exception {
        for (String body : new String[]{"{}", "{\"commentContent\":null}", "{\"commentContent\":\"   \"}"}) {
            mvc.perform(create(body).sessionAttr("loginMember", author)).andExpect(status().isBadRequest());
            mvc.perform(update(body).sessionAttr("loginMember", author)).andExpect(status().isBadRequest());
        }
        verifyNoInteractions(comments);
    }

    @Test
    void stillEnforcesBadWordFilterOnAddAndEdit() throws Exception {
        String body = "{\"commentContent\":\"차단\"}";
        doThrow(new BadWordDetectedException("금칙어")).when(badWords).validateContent("차단");
        when(comments.findById(12)).thenReturn(existing(7));
        mvc.perform(create(body).sessionAttr("loginMember", author)).andExpect(status().isBadRequest());
        mvc.perform(update(body).sessionAttr("loginMember", author)).andExpect(status().isBadRequest());
        verify(comments, never()).insertComment(any());
        verify(comments, never()).updateComment(any());
    }

    @Test
    void deletedCommentCannotReceiveNewLikesOrDirectReplies() throws Exception {
        CommentDTO deleted = existing(9);
        deleted.setCommentDeleteStatus("삭제");
        when(comments.findById(12)).thenReturn(deleted);
        mvc.perform(post("/api/reviews/comments/12/like").sessionAttr("loginMember", author))
                .andExpect(status().isNotFound());
        mvc.perform(create("""
                {"commentContent":"답글","parentId":12}
                """).sessionAttr("loginMember", author)).andExpect(status().isBadRequest());
        verifyNoInteractions(likes);
        verify(comments, never()).insertComment(any());
    }

    @Test
    void rejectsAnotherMembersEditAndDelete() throws Exception {
        when(comments.findById(12)).thenReturn(existing(9));
        mvc.perform(update("""
                {"commentContent":"수정","memberId":9}
                """).sessionAttr("loginMember", author)).andExpect(status().isForbidden());
        mvc.perform(delete("/api/reviews/comments/12").sessionAttr("loginMember", author))
                .andExpect(status().isForbidden());
        verify(comments, never()).updateComment(any());
        verify(comments, never()).deleteComment(12);
    }
}
