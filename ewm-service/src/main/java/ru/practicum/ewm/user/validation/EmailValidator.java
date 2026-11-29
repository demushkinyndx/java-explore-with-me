package ru.practicum.ewm.user.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

public class EmailValidator implements ConstraintValidator<Email, String> {

	private static final int LOCAL_MAX = 64;
	private static final int LABEL_MAX = 63;

	@Override
	public boolean isValid(String value, ConstraintValidatorContext context) {
		if (value == null || value.isBlank()) {
			return true;
		}
		String[] parts = value.split("@", -1);
		if (parts.length != 2) {
			return false;
		}
		String local = parts[0];
		if (local.isEmpty() || local.length() > LOCAL_MAX) {
			return false;
		}
		String[] labels = parts[1].split("\\.", -1);
		for (String label : labels) {
			if (label.isEmpty() || label.length() > LABEL_MAX) {
				return false;
			}
		}
		return true;
	}
}
