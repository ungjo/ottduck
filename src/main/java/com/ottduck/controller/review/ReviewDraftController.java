package com.ottduck.controller.review;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import com.ottduck.dto.member.MemberDTO;
import com.ottduck.dto.review.ReviewDraftDTO;
import com.ottduck.dto.review.ReviewDraftSaveRequest;
import com.ottduck.service.review.ReviewDraftService;

import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;

@RestController
@RequiredArgsConstructor
public class ReviewDraftController {
	
	private final ReviewDraftService draftService;
	
	/** 로그인한 회원의 임시글을 새로 저장하거나 수정한다. */
	@PostMapping("/review/draft/save")
	public ResponseEntity<String> saveDraft(@RequestBody ReviewDraftSaveRequest request, HttpSession session) {
	    MemberDTO loginMember = (MemberDTO) session.getAttribute("loginMember");
	    if (loginMember == null) {
	        return ResponseEntity.status(401).body("UNAUTHORIZED");
	    }

	    // 임시글의 작성자는 로그인 세션에서만 가져온다.
	    ReviewDraftDTO draftDTO = ReviewDraftDTO.builder()
	            .reviewDraftId(request.getReviewDraftId())
	            .memberId(loginMember.getMemberId())
	            .reviewDraftTitle(request.getReviewDraftTitle())
	            .reviewDraftContent(request.getReviewDraftContent())
	            .reviewDraftRelated(request.getReviewDraftRelated())
	            .build();

	    String result = draftService.saveOrUpdateDraft(draftDTO);
	    
	    // 수정할 임시저장 글이 존재하지 않는 경우 404 반환
	    if ("DRAFT_NOT_FOUND".equals(result)) {
	    	return ResponseEntity.status(404).body(result);
	    }

	    return ResponseEntity.ok(result);
	}

	// 2. 임시저장 목록 조회(최대 5개)
	@GetMapping("/review/draft/list")
	public ResponseEntity<?> getDraftList(HttpSession session) {
		MemberDTO loginMember = (MemberDTO) session.getAttribute("loginMember");
		if (loginMember == null) {
			return ResponseEntity.status(401).body("UNAUTHORIZED");
		}

		int memberId = (int) loginMember.getMemberId();
		List<ReviewDraftDTO> list = draftService.getDraftList(memberId);
		return ResponseEntity.ok(list);
	}

	// 3. 임시저장 상세 조회 (불러오기)
	@GetMapping("/review/draft/detail/{draftId}")
	public ResponseEntity<?> getDraftDetail(@PathVariable("draftId") int draftId, HttpSession session) {
		
		MemberDTO loginMember = (MemberDTO) session.getAttribute("loginMember");
		if (loginMember == null) {
			return ResponseEntity.status(401).body("UNAUTHORIZED");
		}
		
		// 로그인한 회원의 번호 가져오기
		int memberId = loginMember.getMemberId();

		// 임시저장 글 번호와 로그인한 회원 번호를 함께 전달
		ReviewDraftDTO draft = draftService.getDraftDetail(draftId, memberId);
		
		// 본인의 임시저장 글이 아니거나 존재하지 않는 경우
		if(draft == null) {
			return ResponseEntity.notFound().build();
		}
		
		return ResponseEntity.ok(draft);
	}

	// 4. 임시저장 삭제
	@DeleteMapping("/review/draft/delete/{draftId}")	//<-이 부분이 빠져있어서 임시저장글 삭제가 안되었음. write.js의 fetch(`/review/draft/delete/${draftId}`, { method: 'DELETE' })와 연결이 안되어있었음.
	public ResponseEntity<String> deleteDraft(@PathVariable("draftId") int draftId, HttpSession session) {
	    MemberDTO loginMember = (MemberDTO) session.getAttribute("loginMember");
	    if (loginMember == null) {
	        return ResponseEntity.status(401).body("UNAUTHORIZED");
	    }

	    // 로그인한 회원의 번호 가져오기
	    int memberId = loginMember.getMemberId();
	    
	    // 임시저장 글 번호와 로그인한 회원 번호를 함께 전달
	    boolean isDeleted = draftService.deleteDraft(draftId, memberId);
	    
	    // 삭제 결과 확인
	    if (isDeleted) {
	        return ResponseEntity.ok("SUCCESS");
	    } else {	    	
	    	// 해당 임시저장 글을 찾지 못했다는 404코드를 반환. Error404 : 요청한 데이터를 찾을 수 없음.
	    	return ResponseEntity.notFound().build();
	    }
	}
}