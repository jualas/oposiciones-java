package es.jualas.oposicionesjava.controller;

import es.jualas.oposicionesjava.domain.QuestionSource;
import es.jualas.oposicionesjava.dto.QuestionCreate;
import es.jualas.oposicionesjava.dto.QuestionOut;
import es.jualas.oposicionesjava.dto.QuestionPageOut;
import es.jualas.oposicionesjava.dto.QuestionReviewPatch;
import es.jualas.oposicionesjava.dto.QuestionTake;
import es.jualas.oposicionesjava.dto.QuestionTopicPatch;
import es.jualas.oposicionesjava.dto.ReviewStatus;
import es.jualas.oposicionesjava.service.PracticeService;
import es.jualas.oposicionesjava.service.QuestionBankService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@Validated
@RestController
@RequestMapping("/api/questions")
public class QuestionController {

	private final PracticeService practice;
	private final QuestionBankService bank;

	public QuestionController(PracticeService practice, QuestionBankService bank) {
		this.practice = practice;
		this.bank = bank;
	}

	@GetMapping("/practice")
	public List<QuestionTake> practice(
			@AuthenticationPrincipal Jwt jwt,
			@RequestParam(defaultValue = "5") @Min(1) @Max(50) int limit,
			@RequestParam(name = "track_id", required = false) Integer trackId,
			@RequestParam(name = "syllabus_uid", required = false) @Size(min = 1, max = 80) String syllabusUid) {
		return practice.practiceSet(AuthenticatedUsers.uid(jwt), limit, trackId, syllabusUid);
	}

	@GetMapping
	public List<QuestionOut> list(
			@AuthenticationPrincipal Jwt jwt,
			@RequestParam(name = "pending_review", required = false) Boolean pendingReview,
			@RequestParam(name = "track_id", required = false) Integer trackId) {
		return bank.list(AuthenticatedUsers.uid(jwt), pendingReview, trackId);
	}

	@GetMapping("/review-queue")
	public QuestionPageOut reviewQueue(
			@AuthenticationPrincipal Jwt jwt,
			@RequestParam(defaultValue = "pending") ReviewStatus status,
			@RequestParam(name = "track_id", required = false) Integer trackId,
			@RequestParam(required = false) QuestionSource source,
			@RequestParam(defaultValue = "0") @Min(0) @Max(100_000) int page,
			@RequestParam(defaultValue = "20") @Min(1) @Max(50) int size) {
		return bank.reviewQueue(AuthenticatedUsers.uid(jwt), status, trackId, source, page, size);
	}

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	public QuestionOut create(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody QuestionCreate body) {
		return bank.create(AuthenticatedUsers.uid(jwt), body);
	}

	@PatchMapping("/{question_id}/review")
	public QuestionOut review(
			@AuthenticationPrincipal Jwt jwt,
			@PathVariable("question_id") Integer questionId,
			@Valid @RequestBody QuestionReviewPatch body) {
		return bank.review(AuthenticatedUsers.uid(jwt), questionId, body);
	}

	@PatchMapping("/{question_id}/topic")
	public QuestionOut changeTopic(
			@AuthenticationPrincipal Jwt jwt,
			@PathVariable("question_id") Integer questionId,
			@Valid @RequestBody QuestionTopicPatch body) {
		return bank.changeTopic(AuthenticatedUsers.uid(jwt), questionId, body.syllabusUid());
	}
}
