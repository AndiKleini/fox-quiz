package com.quizzler.api.questions.domain;

import javax.persistence.AttributeConverter;
import javax.persistence.Converter;

@Converter(autoApply = false)
public class OptionStateConverter implements AttributeConverter<OptionState, Short> {

    @Override
    public Short convertToDatabaseColumn(OptionState state) {
        return state == null ? null : state.getCode();
    }

    @Override
    public OptionState convertToEntityAttribute(Short code) {
        return code == null ? null : OptionState.fromCode(code);
    }
}
