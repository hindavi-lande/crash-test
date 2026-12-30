package com.example.dating.common;

import org.springframework.core.convert.converter.Converter;
import org.springframework.stereotype.Component;

@Component
public class StringToGenderConverter implements Converter<String, Gender> {

    @Override
    public Gender convert(String source) {
        if (source == null || source.isBlank()) {
            return null;
        }
        return Gender.fromString(source);
    }
}
