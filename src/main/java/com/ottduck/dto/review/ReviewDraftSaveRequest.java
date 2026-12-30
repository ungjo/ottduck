package com.ottduck.dto.review;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/** 글쓰기 화면에서 보낸 임시글만 받는다. 작성자와 저장 시각은 서버에서 정한다. */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties({"memberId", "reviewDraftSavedAt"})
public class ReviewDraftSaveRequest {
    private int reviewDraftId;
    private String reviewDraftTitle;
    private String reviewDraftContent;
    private String reviewDraftRelated;
}
