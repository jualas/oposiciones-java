package es.jualas.oposicionesjava.dto;

import java.util.List;

public record QuestionPageOut(List<QuestionOut> items, long total, int page, int size) {
}
