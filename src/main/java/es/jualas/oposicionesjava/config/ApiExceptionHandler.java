package es.jualas.oposicionesjava.config;

import es.jualas.oposicionesjava.service.AdminForbiddenException;
import es.jualas.oposicionesjava.service.AlreadyMemberException;
import es.jualas.oposicionesjava.service.ApiTokenLimitExceededException;
import es.jualas.oposicionesjava.service.ApiTokenManagementForbiddenException;
import es.jualas.oposicionesjava.service.ApiTokenNotFoundException;
import es.jualas.oposicionesjava.service.CatalogUnavailableException;
import es.jualas.oposicionesjava.service.ContentPackageConflictException;
import es.jualas.oposicionesjava.service.ContentPackageNotFoundException;
import es.jualas.oposicionesjava.service.ConvocatoriaCodeAlreadyExistsException;
import es.jualas.oposicionesjava.service.ConvocatoriaInUseException;
import es.jualas.oposicionesjava.service.ConvocatoriaMilestoneNotFoundException;
import es.jualas.oposicionesjava.service.ConvocatoriaNotFoundException;
import es.jualas.oposicionesjava.service.ConvocatoriaNotOpositorException;
import es.jualas.oposicionesjava.service.CorrectIndexOutOfRangeException;
import es.jualas.oposicionesjava.service.CuerpoNotFoundException;
import es.jualas.oposicionesjava.service.CuerpoNotPreparableException;
import es.jualas.oposicionesjava.service.EmailAlreadyRegisteredException;
import es.jualas.oposicionesjava.service.EntitlementAlreadyGrantedException;
import es.jualas.oposicionesjava.service.EntitlementNotFoundException;
import es.jualas.oposicionesjava.service.GroupNotFoundException;
import es.jualas.oposicionesjava.service.InactiveUserException;
import es.jualas.oposicionesjava.service.InvalidAttemptIndexException;
import es.jualas.oposicionesjava.service.InvalidContentPackageException;
import es.jualas.oposicionesjava.service.InvalidConvocatoriaDataException;
import es.jualas.oposicionesjava.service.InvalidCredentialsException;
import es.jualas.oposicionesjava.service.InvalidScheduleException;
import es.jualas.oposicionesjava.service.MemberNotOpositorException;
import es.jualas.oposicionesjava.service.NotGroupMemberException;
import es.jualas.oposicionesjava.service.NotOpositorException;
import es.jualas.oposicionesjava.service.QuestionNotFoundException;
import es.jualas.oposicionesjava.service.RegistrationRoleNotAllowedException;
import es.jualas.oposicionesjava.service.SlugAlreadyExistsException;
import es.jualas.oposicionesjava.service.SyllabusAdminForbiddenException;
import es.jualas.oposicionesjava.service.SyllabusItemNotFoundException;
import es.jualas.oposicionesjava.service.SyllabusNotFoundException;
import es.jualas.oposicionesjava.service.TooManyApiTokenRequestsException;
import es.jualas.oposicionesjava.service.TooManyLoginAttemptsException;
import es.jualas.oposicionesjava.service.TopicNotValidException;
import es.jualas.oposicionesjava.service.TrackMissingException;
import es.jualas.oposicionesjava.service.TrackNotAssignableException;
import es.jualas.oposicionesjava.service.TrackRequiredException;
import es.jualas.oposicionesjava.service.TrainerForbiddenException;
import es.jualas.oposicionesjava.service.TrainerNotFoundException;
import es.jualas.oposicionesjava.service.UserConvocatoriaAlreadyExistsException;
import es.jualas.oposicionesjava.service.UserConvocatoriaNotFoundException;
import es.jualas.oposicionesjava.service.UserMissingException;
import es.jualas.oposicionesjava.service.UserMustRegisterException;
import es.jualas.oposicionesjava.service.UserNotValidException;
import jakarta.validation.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;

@RestControllerAdvice
public class ApiExceptionHandler {

	@ExceptionHandler(MethodArgumentNotValidException.class)
	ProblemDetail validation(MethodArgumentNotValidException ex) {
		ProblemDetail problem = ProblemDetail.forStatus(HttpStatus.UNPROCESSABLE_CONTENT);
		problem.setTitle("Datos no válidos");
		problem.setDetail(ex.getBindingResult().getFieldErrors().stream()
			.findFirst()
			.map(err -> err.getField() + ": " + err.getDefaultMessage())
			.orElse("La petición no es válida"));
		return problem;
	}

	@ExceptionHandler(IllegalArgumentException.class)
	ProblemDetail badRequest(IllegalArgumentException ex) {
		return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, ex.getMessage());
	}

	@ExceptionHandler(CuerpoNotPreparableException.class)
	ProblemDetail cuerpoNotPreparable(CuerpoNotPreparableException ex) {
		return problem(HttpStatus.BAD_REQUEST, "Petición no válida", ex.getMessage());
	}

	@ExceptionHandler(CatalogUnavailableException.class)
	ProblemDetail catalogUnavailable(CatalogUnavailableException ex) {
		return problem(HttpStatus.SERVICE_UNAVAILABLE, "Catálogo no disponible", ex.getMessage());
	}

	@ExceptionHandler({
		InvalidAttemptIndexException.class,
		TrackNotAssignableException.class,
		MemberNotOpositorException.class,
		CorrectIndexOutOfRangeException.class,
		ConvocatoriaNotOpositorException.class
	})
	ProblemDetail badRequestDomain(RuntimeException ex) {
		return problem(HttpStatus.BAD_REQUEST, "Petición no válida", ex.getMessage());
	}

	@ExceptionHandler({
		InvalidScheduleException.class,
		InvalidContentPackageException.class,
		InvalidConvocatoriaDataException.class,
		TrackRequiredException.class,
		TopicNotValidException.class
	})
	ProblemDetail invalidSchedule(RuntimeException ex) {
		return problem(HttpStatus.UNPROCESSABLE_CONTENT, "Datos no válidos", ex.getMessage());
	}

	@ExceptionHandler({ConstraintViolationException.class, HandlerMethodValidationException.class})
	ProblemDetail constraint(Exception ex) {
		ProblemDetail problem = ProblemDetail.forStatus(HttpStatus.UNPROCESSABLE_CONTENT);
		problem.setTitle("Datos no válidos");
		problem.setDetail(ex.getMessage() == null ? "La petición no es válida" : ex.getMessage());
		return problem;
	}

	@ExceptionHandler({
		QuestionNotFoundException.class,
		GroupNotFoundException.class,
		SyllabusNotFoundException.class,
		SyllabusItemNotFoundException.class,
		UserMustRegisterException.class,
		TrainerNotFoundException.class,
		EntitlementNotFoundException.class,
		UserMissingException.class,
		TrackMissingException.class,
		CuerpoNotFoundException.class,
		ContentPackageNotFoundException.class,
		ApiTokenNotFoundException.class,
		ConvocatoriaNotFoundException.class,
		ConvocatoriaMilestoneNotFoundException.class,
		UserConvocatoriaNotFoundException.class
	})
	ProblemDetail notFound(RuntimeException ex) {
		return problem(HttpStatus.NOT_FOUND, "No encontrado", ex.getMessage());
	}

	@ExceptionHandler(InvalidCredentialsException.class)
	ProblemDetail unauthorized(InvalidCredentialsException ex) {
		return problem(HttpStatus.UNAUTHORIZED, "No autenticado", ex.getMessage());
	}

	@ExceptionHandler(UserNotValidException.class)
	ProblemDetail userNotValid(UserNotValidException ex) {
		return problem(HttpStatus.UNAUTHORIZED, "No autenticado", ex.getMessage());
	}

	@ExceptionHandler({
		RegistrationRoleNotAllowedException.class,
		InactiveUserException.class,
		NotOpositorException.class,
		NotGroupMemberException.class,
		SyllabusAdminForbiddenException.class,
		TrainerForbiddenException.class,
		AdminForbiddenException.class,
		ApiTokenManagementForbiddenException.class
	})
	ProblemDetail forbidden(RuntimeException ex) {
		return problem(HttpStatus.FORBIDDEN, "Acceso denegado", ex.getMessage());
	}

	@ExceptionHandler({
		EmailAlreadyRegisteredException.class,
		AlreadyMemberException.class,
		SlugAlreadyExistsException.class,
		EntitlementAlreadyGrantedException.class,
		ContentPackageConflictException.class,
		ApiTokenLimitExceededException.class,
		ConvocatoriaCodeAlreadyExistsException.class,
		ConvocatoriaInUseException.class,
		UserConvocatoriaAlreadyExistsException.class
	})
	ProblemDetail conflict(RuntimeException ex) {
		return problem(HttpStatus.CONFLICT, "Conflicto", ex.getMessage());
	}

	@ExceptionHandler(DataIntegrityViolationException.class)
	ProblemDetail integrity(DataIntegrityViolationException ex) {
		return problem(HttpStatus.CONFLICT, "Conflicto", "Email ya registrado");
	}

	@ExceptionHandler({TooManyLoginAttemptsException.class, TooManyApiTokenRequestsException.class})
	ProblemDetail tooMany(RuntimeException ex) {
		return problem(HttpStatus.TOO_MANY_REQUESTS, "Límite de peticiones", ex.getMessage());
	}

	private static ProblemDetail problem(HttpStatus status, String title, String detail) {
		ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
		problem.setTitle(title);
		return problem;
	}
}
