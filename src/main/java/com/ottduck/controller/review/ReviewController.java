package com.ottduck.controller.review;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.multipart.MultipartFile;

import com.ottduck.dto.comment.CommentDTO;
import com.ottduck.dto.GenreCategoryDTO;
import com.ottduck.dto.member.MemberDTO;
import com.ottduck.dto.review.ReviewDTO;
import com.ottduck.exception.BadWordDetectedException;
import com.ottduck.exception.ReviewNotFoundException;
import com.ottduck.service.admin.BadWordService;
import com.ottduck.service.comment.CommentService;
import com.ottduck.service.GenreCategoryService;
import com.ottduck.service.review.ReviewDraftService;
import com.ottduck.service.review.ReviewService;
import com.ottduck.service.review.ReviewService.LikeResult;

import jakarta.servlet.http.HttpSession;
import lombok.Data;
import lombok.RequiredArgsConstructor;

import java.io.InputStream;
import java.util.Iterator;
import java.util.Locale;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;

import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequiredArgsConstructor
public class ReviewController {
	
	private final GenreCategoryService genreCategoryService;
	private final ReviewService reviewService;
	private final CommentService commentService;
	private final ReviewDraftService reviewDraftService;
	private final BadWordService badWordService;
	
	// application.properties의 ottduck.upload.path값을 가져옴
	@Value("${ottduck.upload.path}")
	private String uploadPath;

	// 1) 작성 폼으로 이동
	@GetMapping("/review/write")
	public String writeForm(@RequestParam(value="error", required=false) String error,
			HttpSession session, Model model) {
		// 세션에 loginMember가 없으면 => 로그인 페이지로 이동
		if(session.getAttribute("loginMember") == null) {
			return "redirect:/login";
		}

		// 모달에서 선택한 취향을 genre_category 테이블로 넘기기
		model.addAttribute("genres", genreCategoryService.getAllGenres());

		// 금칙어 포함으로 등록이 막혀 되돌아온 경우 안내 문구 표시
		if("badword".equals(error)) {
			model.addAttribute("formError", "금칙어가 포함되어 있어 등록할 수 없습니다. 내용을 수정한 후 다시 시도해주세요.");
		} else if ("image".equals(error)) {
			model.addAttribute("formError", "1,600만 픽셀 이하의 정상적인 JPG, JPEG, PNG 이미지만 업로드할 수 있습니다.");
		}

		return "review/write";
	}
	
	// 2) 리뷰 글 작성
	@PostMapping("/review/write")
	public String write(ReviewDTO reviewDTO, HttpSession session,
			@RequestParam(value="genreCategoryIds", required=false) List<Integer> genreCategoryIds, 
			@RequestParam(value="reviewDraftId", defaultValue="0") int reviewDraftId, 
			RedirectAttributes redirectAttributes) throws IOException {
		
		// 로그인 여부 확인
		if(session.getAttribute("loginMember") == null) {
			return "redirect:/login";
		}
		
		// 세션에서 로그인 회원 정보 꺼내기(작성자 정보)
		MemberDTO loginMember = (MemberDTO)session.getAttribute("loginMember");
		
		// ReviewDTO에 작성자 번호(memberId) 설정
		reviewDTO.setMemberId(loginMember.getMemberId());
		
		// 게시글 입력값 유효성 검사
		String errorMessage = reviewService.validateReviewForm(reviewDTO);
		
		if(errorMessage != null) {
			redirectAttributes.addFlashAttribute("formError", errorMessage);
			
			// 작성 중이던 입력값 유지
			keepReviewInput(reviewDTO, genreCategoryIds, reviewDraftId, redirectAttributes);
			
			return "redirect:/review/write";
		}
		
		try {
			// 금칙어 포함 여부를 파일 저장 전에 먼저 검사해서 불필요한 업로드를 막음 (제목/본문/관련 작품 모두 검사)
			badWordService.validateContent(reviewDTO.getReviewTitle());
			badWordService.validateContent(reviewDTO.getReviewContent());
			badWordService.validateContent(reviewDTO.getReviewRelated());
		} catch (BadWordDetectedException e) {
			// 금칙어 포함 시 작성 중이던 입력값 유지
			keepReviewInput(reviewDTO, genreCategoryIds, reviewDraftId, redirectAttributes);
			
			// 글쓰기 폼으로 되돌아가서 안내 문구를 보여줌
			return "redirect:/review/write?error=badword";
		}

		if(reviewDTO.getImgFile() != null && !reviewDTO.getImgFile().isEmpty()) {
			// 파일 저장 후 DB에 저장할 파일명을 reviewDTO에 세팅
			String savedFileName = saveFile(reviewDTO.getImgFile());
			
			// 이미지 검증 실패 시 작성 중이던 입력값 유지
			if(savedFileName == null) {
				keepReviewInput(reviewDTO, genreCategoryIds, reviewDraftId, redirectAttributes);
				
				return "redirect:/review/write?error=image";
			}
			
			reviewDTO.setReviewImg(savedFileName);
		}

		// 게시글 저장
		reviewService.write(reviewDTO, genreCategoryIds);

		// 게시글 등록 성공 시 로그인한 회원의 임시저장 글만 자동 삭제
		if(reviewDraftId > 0) {
			reviewDraftService.deleteDraft(
				reviewDraftId,
				loginMember.getMemberId()
			);
		}

		// 저장 완료 후 메인 화면으로 이동
		return "redirect:/";
	}
	
	private void keepReviewInput(ReviewDTO reviewDTO,
			List<Integer> genreCategoryIds,
			int reviewDraftId,
			RedirectAttributes redirectAttributes) {
		
		// 사용자가 입력한 게시글 정보
		ReviewDTO reviewInput = new ReviewDTO();
		
		reviewInput.setReviewTitle(reviewDTO.getReviewTitle());
		reviewInput.setReviewContent(reviewDTO.getReviewContent());
		reviewInput.setReviewRelated(reviewDTO.getReviewRelated());
		reviewInput.setReviewPlatform(reviewDTO.getReviewPlatform());
		reviewInput.setReviewRating(reviewDTO.getReviewRating());
		
		// 작성했던 게시글 정보 전달
		redirectAttributes.addFlashAttribute("reviewInput", reviewInput);
		
		// 선택했던 장르 정보 전달
		redirectAttributes.addFlashAttribute("selectedGenreIds",
				genreCategoryIds != null ? genreCategoryIds : List.of());
		
		// 불러왔던 임시저장 글 번호 전달
		redirectAttributes.addFlashAttribute("reviewDraftId", reviewDraftId);
	}


	// 3) 게시글 상세보기
	@GetMapping("/review/{reviewId}")
	public String detail(@PathVariable("reviewId") int reviewId, Model model, HttpSession session) {
		
		ReviewDTO review = reviewService.findById(reviewId);
		
		// 같은 세션에서 최초로 조회하는 게시글인 경우에만 조회수 증가
		if(isFirstViewInSession(session, reviewId)) {
			reviewService.increaseHit(review, reviewId);
		}
		
		// 조회 결과를 화면에 전달
		model.addAttribute("review", review);

		// 좋아요/북마크 버튼 초기 상태(로그인 상태일 때만 의미가 있음)
		MemberDTO loginMember = (MemberDTO) session.getAttribute("loginMember");
		boolean liked = loginMember != null && reviewService.isLikedByMember(reviewId, loginMember.getMemberId());
		boolean bookmarked = loginMember != null && reviewService.isBookmarkedByMember(reviewId, loginMember.getMemberId());
		model.addAttribute("liked", liked);
		model.addAttribute("bookmarked", bookmarked);
		model.addAttribute("likeCount", reviewService.getLikeCount(reviewId));

		// 댓글/대댓글 목록 (로그인 상태면 좋아요 여부까지 함께 조회)
		Integer viewerMemberId = loginMember != null ? loginMember.getMemberId() : null;
		List<CommentDTO> comments = commentService.getComments(reviewId, viewerMemberId);
		model.addAttribute("comments", comments);
		// 대댓글의 대댓글까지 트리로 내려오므로 개수도 재귀적으로 집계
		model.addAttribute("commentCount", countComments(comments));

		// 베스트 댓글 미리보기(상위 3개, 좋아요 많은 순)
		List<CommentDTO> bestComments = comments.stream()
				.filter(CommentDTO::isBest)
				.sorted(Comparator.comparingInt(CommentDTO::getLikeCount).reversed())
				.collect(Collectors.toList());
		model.addAttribute("bestComments", bestComments);
		return "review/detail";
	}

	// 4) 게시글 수정 폼으로 이동 - 작성자 본인만 접근 가능
	@GetMapping("/review/{reviewId}/update")
	public String updateForm(@PathVariable("reviewId") int reviewId,
			@RequestParam(value="error", required=false) String error,
			Model model, HttpSession session) {
		MemberDTO loginMember = (MemberDTO) session.getAttribute("loginMember");
		if (loginMember == null) {
			return "redirect:/login";
		}

		// 수정 폼 진입은 실제 조회가 아니므로 조회수를 올리지 않음
		ReviewDTO review = reviewService.findById(reviewId);
		if (review.getMemberId() != loginMember.getMemberId()) {
			return "redirect:/review/" + reviewId;
		}
		
		model.addAttribute("review", review);
		model.addAttribute("genres", genreCategoryService.getAllGenres());
		model.addAttribute("likeCount", reviewService.getLikeCount(reviewId));
		model.addAttribute("commentCount", countComments(commentService.getComments(reviewId, null)));
		
		// 수정 실패로 전달받은 입력값이 없으면 DB의 기존 게시글 정보 사용
		if(!model.containsAttribute("reviewInput")) {
			model.addAttribute("reviewInput", review);
		}
		
		// 수정 실패로 전달받은 장르 정보가 없으면 DB의 기존 장르 정보 사용
		// 장르 칩 모달에서 이미 선택돼있던 장르를 미리 체크 표시하기 위한 id 집합
		if(!model.containsAttribute("selectedGenreIds")) {
			model.addAttribute("selectedGenreIds", review.getGenreList().stream()
					.map(GenreCategoryDTO::getGenreCategoryId)
					.collect(Collectors.toSet()));
		}

		// 금칙어 포함으로 수정이 막혀 되돌아온 경우 안내 문구 표시
		if ("badword".equals(error)) {
			model.addAttribute("formError", "금칙어가 포함되어 있어 수정할 수 없습니다. 내용을 수정한 후 다시 시도해주세요.");
		} else if ("image".equals(error)) {
			model.addAttribute("formError", "1,600만 픽셀 이하의 정상적인 JPG, JPEG, PNG 이미지만 업로드할 수 있습니다.");
		}

		return "review/update";
	}

	// 5) 게시글 수정 처리 - 작성자 본인만 가능 (검증은 ReviewService에서)
	@PostMapping("/review/{reviewId}/update")
	public String update(@PathVariable("reviewId") int reviewId, ReviewDTO reviewDTO, HttpSession session,
			@RequestParam(value="genreCategoryIds", required=false) List<Integer> genreCategoryIds, RedirectAttributes redirectAttributes) throws IOException {
		MemberDTO loginMember = (MemberDTO) session.getAttribute("loginMember");
		if (loginMember == null) {
			return "redirect:/login";
		}
		reviewDTO.setReviewId(reviewId);
		
		// 게시글 입력값 유효성 검사
		String errorMessage = reviewService.validateReviewForm(reviewDTO);
		
		if(errorMessage != null) {
			redirectAttributes.addFlashAttribute("formError", errorMessage);
			
			// 수정 중이던 입력값 유지
			keepReviewInput(reviewDTO, genreCategoryIds, 0, redirectAttributes);
			
			return "redirect:/review/"+reviewId+"/update";
		}

		if (reviewDTO.getImgFile() != null && !reviewDTO.getImgFile().isEmpty()) {
			// 새 이미지를 첨부한 경우에만 저장하고 교체 (미첨부 시 ReviewService에서 기존 이미지 유지)
			String savedFileName = saveFile(reviewDTO.getImgFile());
			
			// 이미지 검증 실패 시 게시글 수정 중단
			if(savedFileName == null) {
				keepReviewInput(reviewDTO, genreCategoryIds, 0, redirectAttributes);
				
				return "redirect:/review/"+reviewId+"/update?error=image";
			}
			
			reviewDTO.setReviewImg(savedFileName);
			
		}

		try {
			reviewService.update(reviewDTO, genreCategoryIds, loginMember.getMemberId());
		} catch (BadWordDetectedException e) {
			// 금칙어 포함 시 수정 중이던 입력값 유지
			keepReviewInput(reviewDTO, genreCategoryIds, 0, redirectAttributes);
			
			return "redirect:/review/" + reviewId + "/update?error=badword";
		} catch (IllegalStateException e) {
			return "redirect:/review/" + reviewId;
		}

		return "redirect:/review/" + reviewId;
	}

	// 6) 게시글 삭제 - 작성자 본인 또는 관리자 가능 (하드 삭제, 관리자는 소유권 체크 없이 삭제)
	@DeleteMapping("/review/{reviewId}")
	@ResponseBody
	public ResponseEntity<Void> delete(@PathVariable("reviewId") int reviewId, HttpSession session) {
		MemberDTO loginMember = (MemberDTO) session.getAttribute("loginMember");
		if (loginMember == null) {
			return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
		}
		try {
			if ("관리자".equals(loginMember.getMemberGrade())) {
				reviewService.deleteByAdmin(reviewId);
			} else {
				reviewService.delete(reviewId, loginMember.getMemberId());
			}
			return ResponseEntity.noContent().build();
		} catch (ReviewNotFoundException e) {
			return ResponseEntity.notFound().build();
		} catch (IllegalStateException e) {
			return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
		}
	}

	// 좋아요 토글
	@PostMapping("/review/{reviewId}/like")
	@ResponseBody
	public ResponseEntity<?> toggleLike(@PathVariable("reviewId") int reviewId, HttpSession session) {
		MemberDTO loginMember = (MemberDTO) session.getAttribute("loginMember");
		if (loginMember == null) {
			return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
		}
		LikeResult result = reviewService.toggleLike(reviewId, loginMember.getMemberId());
		return ResponseEntity.ok(Map.of("liked", result.isLiked(), "likeCount", result.getLikeCount()));
	}

	// 북마크 토글
	@PostMapping("/review/{reviewId}/bookmark")
	@ResponseBody
	public ResponseEntity<?> toggleBookmark(@PathVariable("reviewId") int reviewId, HttpSession session) {
		MemberDTO loginMember = (MemberDTO) session.getAttribute("loginMember");
		if (loginMember == null) {
			return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
		}
		boolean bookmarked = reviewService.toggleBookmark(reviewId, loginMember.getMemberId());
		return ResponseEntity.ok(Map.of("bookmarked", bookmarked));
	}

	// 게시글 신고 등록
	@PostMapping("/review/{reviewId}/report")
	@ResponseBody
	public ResponseEntity<?> report(@PathVariable("reviewId") int reviewId,
			@RequestBody ReportRequest request, HttpSession session) {
		MemberDTO loginMember = (MemberDTO) session.getAttribute("loginMember");
		if (loginMember == null) {
			return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
		}
		try {
			reviewService.reportReview(reviewId, loginMember.getMemberId(), request.getReason(), request.getContent());
		} catch (IllegalStateException e) {
			return ResponseEntity.status(HttpStatus.CONFLICT).body(e.getMessage());
		}
		return ResponseEntity.ok().build();
	}

	// 신고 등록 요청 바디 - { reason, content }
	@Data
	static class ReportRequest {
		private String reason;
		private String content;
	}

	// 댓글 트리(대댓글의 대댓글 포함) 전체 개수를 재귀적으로 집계
	private int countComments(List<CommentDTO> comments) {
		int count = 0;
		for (CommentDTO c : comments) {
			count += 1 + countComments(c.getReplies());
		}
		return count;
	}

	// 세션에 이 게시글을 조회한 이력이 있는지 확인
	@SuppressWarnings("unchecked")
	private boolean isFirstViewInSession(HttpSession session, int reviewId) {
		// Set : 중복된 값을 저장하지 않는 자료구조, HashSet : Set을 구현한 클래스 
		Set<Integer> viewedReviewIds = (Set<Integer>) session.getAttribute("viewedReviewIds");
		if (viewedReviewIds == null) {
			viewedReviewIds = new HashSet<>();
			session.setAttribute("viewedReviewIds", viewedReviewIds);
		}
		return viewedReviewIds.add(reviewId);	// 중복된 값이 들어오면 false 반환, 새로운 값이 들어와서 추가되면 true 반환
	}

	// 업로드 이미지의 확장자와 실제 파일 내용 검증
	private boolean isValidImage(MultipartFile file) {
		String originalName = file.getOriginalFilename();
		
		// 파일이 없는 경우
		if(originalName == null || originalName.isBlank()) {
			return false;
		}
		
		// 확장자가 없는 경우
		int dotIndex = originalName.lastIndexOf(".");
		if (dotIndex <= 0) {
			return false;
		}
		
		// 확장자를 추출하고 소문자로 변환
		String ext = originalName.substring(dotIndex + 1).toLowerCase(Locale.ROOT);
		
		// 허용된 확장자인지 확인
		if(!Set.of("jpg", "jpeg", "png").contains(ext)) {
			return false;
		}
		
		// 실제 파일 내용이 해당 이미지 형식인지 확인
		try(InputStream input = file.getInputStream();
				ImageInputStream imageInput = ImageIO.createImageInputStream(input)){
			
			if(imageInput == null) {
				return false;
			}
			
			Iterator<ImageReader> readers = ImageIO.getImageReadersBySuffix(ext);
			
			if(!readers.hasNext()) {
				return false;
			}
			
			ImageReader reader = readers.next();
			
			try {
				reader.setInput(imageInput);
				
				// 과도하게 큰 이미지로 인한 메모리 사용 방지
				long pixels = (long) reader.getWidth(0) * reader.getHeight(0);
				
				if(pixels > 16_000_000L) {
					return false;
				}
				
				return reader.read(0) != null;
			}finally {
				reader.dispose();
			}
		}catch(IOException e) {
			return false;
		}
	}
	
//	----- 파일 저장 메서드 -----
//	반환값 : DB에 저장할 새 파일명(UUID기반)
	private String saveFile(MultipartFile file) throws IOException{
		
		// 이미지 검증 실패 시 파일 저장 중단
		if(!isValidImage(file)) {
			return null;
		}
		
//		(1) 원본 파일명에서 확장자 추출
//		getOriginalFilename() : 사용자 PC에서 원본 파일명을 반환
//					ex) "pizza.jpg"
//		lastIndexOf(".") : 마지막 점(.) 위치 찾기
//		substring(점위치) : 점 포함 이후 문자열 추출 -> ".jpg"
		String originalName = file.getOriginalFilename();
		String ext = originalName.substring(originalName.lastIndexOf("."));
		String savedName = UUID.randomUUID().toString() + ext;
		
		File uploadDir = new File(uploadPath);
		if(!uploadDir.exists()) {
			uploadDir.mkdirs();
		}
		
		Path savePath = Paths.get(uploadPath + savedName);
		Files.copy(file.getInputStream(), savePath);
		
		return savedName;
	}
}